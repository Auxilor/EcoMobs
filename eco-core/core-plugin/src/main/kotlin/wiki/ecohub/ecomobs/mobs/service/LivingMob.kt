package wiki.ecohub.ecomobs.mobs.service

import wiki.ecohub.ecomobs.api.event.EcoMobDespawnEvent
import wiki.ecohub.ecomobs.api.event.EcoMobStageChangeEvent
import wiki.ecohub.ecomobs.api.mob.LivingMob as LivingMobApi
import wiki.ecohub.ecomobs.api.mob.TopDamager
import wiki.ecohub.ecomobs.mobs.integration.events.MobEvent
import wiki.ecohub.ecomobs.stages.service.DamageStage
import wiki.ecohub.ecomobs.stages.service.DamageStageTracker
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import org.bukkit.entity.Mob
import org.bukkit.entity.Player
import org.bukkit.persistence.PersistentDataType
import wiki.ecohub.core.platform.namespacedKeyOf
import wiki.ecohub.core.scheduler.EcoTask
import wiki.ecohub.core.stdlib.NamedValue
import wiki.ecohub.game.entity.toDispatcher
import wiki.ecohub.rules.chain.Chain
import wiki.ecohub.rules.trigger.DispatchedTrigger
import wiki.ecohub.rules.trigger.TriggerData
import wiki.ecohub.ui.text.formatEco

private const val TICKS_PER_SECOND = 20

private val tickKey = namespacedKeyOf(namespace = "ecomobs", key = "tick")
private val stageIndexKey = namespacedKeyOf(namespace = "ecomobs", key = "stage_index")
private val stageRemainingKey = namespacedKeyOf(namespace = "ecomobs", key = "stage_remaining")

/**
 * A spawned mob, ticking for as long as it is alive and loaded.
 *
 * In `handleRemove`: Untracking stays outside the guard: kill(removeTracking = false) leaves the
 * mob tracked on purpose, and a later despawn must still be able to drop it.
 *
 * In `handleRemove`: On Folia the entity's task can retire on one thread while another cancels it,
 * so the handlers below can be reached twice for one removal.
 */
class LivingMob(
    override val mob: EcoMob,
    override val entity: Mob,
    private val runtime: MobRuntime,
    private val trackingRemovalCallback: () -> Unit
) : LivingMobApi {
    // The flags below are written from the entity's ticker and read from elsewhere: the
    // onRetired callback, chunk unload, and placeholder reads on other regions. Volatile
    // so none of those can see a stale value.
    @Volatile
    private var ticker: EcoTask? = null

    @Volatile
    private var isRunning = false

    @Volatile
    private var tick = 0

    // Set when the entity's chunk unloads, so the removal that follows isn't treated as a despawn.
    @Volatile
    private var isUnloaded = false

    // Set once the removal handlers have run, so a retire racing a cancel can't fire them twice.
    @Volatile
    private var hasHandledRemove = false

    // Fix for drops being sent twice
    @Volatile
    private var hasBeenKilled = false

    private val tickHandlers = CopyOnWriteArrayList<TickHandler>()

    override val isAlive: Boolean
        get() = entity.isValid

    override val displayName: String
        get() = runtime.placeholders.format(mob.rawDisplayName, this).formatEco()

    override val ticksLeft: Int
        get() = mob.lifespan - tick

    val stageTracker = if (mob.usesDamageStages) {
        DamageStageTracker(mob.damageStages, ::triggerStageEffects) { previousStage, stage, stageNumber, player ->
            runtime.events.dispatch(EcoMobStageChangeEvent(this, previousStage, stage, stageNumber, player))
        }
    } else {
        null
    }

    override val damageStage: DamageStage?
        get() = stageTracker?.stage

    override val damageStageNumber: Int
        get() = stageTracker?.stageNumber ?: 0

    override val damageStageProgress: Double
        get() = stageTracker?.stageProgress ?: 1.0

    override val stageRemaining: Double
        get() = stageTracker?.remaining ?: 0.0

    override val topDamagers: List<TopDamager>
        get() = mob.runtime.topDamagers.getDamagers(entity).map { TopDamager(it.uuid, it.damage) }

    override val lastDamager: UUID?
        get() = mob.runtime.topDamagers.getLastDamager(entity)

    fun addTickHandler(handler: TickHandler) {
        tickHandlers += handler
    }

    /**
     * Dead also covers unloaded, which is handled by ChunkHandler before this runs.
     *
     * A freshly loaded entity may not be valid until the server starts tracking it.
     */
    fun startTicking() {
        check(!isRunning) { "Ticking already started" }

        isRunning = true
        ticker = runtime.plugin.scheduler.onEntity(entity)
            .onRetired {
                if (!isUnloaded) {
                    handleRemove()
                }
            }
            .runTimer({ task ->
                if (entity.isDead) {
                    task.cancel()
                    handleRemove()
                } else if (isAlive) {
                    for (handler in tickHandlers) {
                        handler.tick(this, tick)
                    }

                    tick++

                    if (tick % TICKS_PER_SECOND == 0) {
                        entity.saveMobState(tick, stageTracker)
                    }
                }
            }, 1, 1)
    }

    /** Load state saved by a previous instance of this mob, e.g. before its chunk unloaded. */
    fun loadState() {
        val container = entity.persistentDataContainer

        tick = container.get(tickKey, PersistentDataType.INTEGER) ?: 0

        val stageIndex = container.get(stageIndexKey, PersistentDataType.INTEGER) ?: return
        val stageRemaining = container.get(stageRemainingKey, PersistentDataType.DOUBLE) ?: return
        stageTracker?.restore(stageIndex, stageRemaining)
    }

    /** Stop tracking the mob as its chunk unloads. It is restored when the chunk loads again. */
    fun unload() {
        entity.saveMobState(tick, stageTracker)
        isUnloaded = true
        handleRemove()
    }

    fun handleEvent(event: MobEvent, trigger: DispatchedTrigger) {
        if (mob.hasEffects(event)) {
            addMobPlaceholders(trigger)
        }

        mob.handleEvent(event, trigger)
    }

    private fun addMobPlaceholders(trigger: DispatchedTrigger) {
        for (placeholder in runtime.placeholders.all()) {
            trigger.addPlaceholder(NamedValue(identifier = placeholder.id, value = placeholder.getValue(this)))
        }

        for (placeholder in runtime.topDamagers.generatePlaceholders(entity)) {
            trigger.addPlaceholder(placeholder)
        }
    }

    private fun triggerStageEffects(effects: Chain, player: Player?) {
        val trigger = TriggerData(
            player = player,
            victim = entity,
            location = entity.location
        ).dispatch(entity.toDispatcher())

        addMobPlaceholders(trigger)
        effects.trigger(trigger)
    }

    override fun kill(player: Player?, removeTracking: Boolean) {
        handleRemove(removeTracking = removeTracking, forgetDamagers = !entity.isDead)

        if (!hasBeenKilled) {
            mob.spawnDrops(entity.location, player)
        }

        hasBeenKilled = true

        if (!entity.isDead) {
            entity.remove()
        }
    }

    override fun despawn() {
        discard()
        runtime.events.dispatch(EcoMobDespawnEvent(this))
    }

    /** Remove the mob without a death or despawn: no drops, no despawn event, no effects. */
    fun discard() {
        entity.remove()
        handleRemove()
    }

    private fun handleRemove(removeTracking: Boolean = true, forgetDamagers: Boolean = true) {
        ticker?.cancel()

        if (removeTracking) {
            trackingRemovalCallback()
        }

        if (hasHandledRemove) {
            return
        }

        hasHandledRemove = true

        if (forgetDamagers) {
            runtime.topDamagers.forget(entity.uniqueId)
        }

        for (handler in tickHandlers) {
            handler.onRemove(this, tick)
        }
    }
}

private fun Mob.saveMobState(tick: Int, stageTracker: DamageStageTracker?) {
    val container = persistentDataContainer

    container.set(tickKey, PersistentDataType.INTEGER, tick)

    if (stageTracker != null) {
        container.set(stageIndexKey, PersistentDataType.INTEGER, stageTracker.index)
        container.set(stageRemainingKey, PersistentDataType.DOUBLE, stageTracker.remaining)
    }
}
