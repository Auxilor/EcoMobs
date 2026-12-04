package com.willfp.ecomobs.mobs.service

import com.willfp.ecomobs.api.event.EcoMobDespawnEvent
import com.willfp.ecomobs.api.event.EcoMobStageChangeEvent
import com.willfp.ecomobs.api.mob.LivingMob as LivingMobApi
import com.willfp.ecomobs.api.mob.TopDamager
import com.willfp.ecomobs.mobs.integration.events.MobEvent
import com.willfp.ecomobs.stages.service.DamageStage
import com.willfp.ecomobs.stages.service.DamageStageTracker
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

private val tickKey = namespacedKeyOf("ecomobs", "tick")
private val stageIndexKey = namespacedKeyOf("ecomobs", "stage_index")
private val stageRemainingKey = namespacedKeyOf("ecomobs", "stage_remaining")

/** A spawned mob, ticking for as long as it is alive and loaded. */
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
        DamageStageTracker(mob.damageStages, ::triggerStageEffects, ::fireStageChange)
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

    fun startTicking() {
        check(!isRunning) { "Ticking already started" }

        isRunning = true
        ticker = runtime.plugin.scheduler.on(entity)
            .onRetired {
                if (!isUnloaded) {
                    handleRemove()
                }
            }
            .runTimer({ task ->
                // Dead also covers unloaded, which is handled by ChunkHandler before this runs.
                if (entity.isDead) {
                    task.cancel()
                    handleRemove()
                    return@runTimer
                }

                // A freshly loaded entity may not be valid until the server starts tracking it.
                if (!isAlive) {
                    return@runTimer
                }

                for (handler in tickHandlers) {
                    handler.tick(this, tick)
                }

                tick++

                if (tick % 20 == 0) {
                    saveState()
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

    private fun saveState() {
        val container = entity.persistentDataContainer

        container.set(tickKey, PersistentDataType.INTEGER, tick)

        if (stageTracker != null) {
            container.set(stageIndexKey, PersistentDataType.INTEGER, stageTracker.index)
            container.set(stageRemainingKey, PersistentDataType.DOUBLE, stageTracker.remaining)
        }
    }

    /** Stop tracking the mob as its chunk unloads. It is restored when the chunk loads again. */
    fun unload() {
        saveState()
        isUnloaded = true
        handleRemove()
    }

    fun handleEvent(event: MobEvent, trigger: DispatchedTrigger) {
        addMobPlaceholders(trigger)
        mob.handleEvent(event, trigger)
    }

    private fun addMobPlaceholders(trigger: DispatchedTrigger) {
        for (placeholder in runtime.placeholders.all()) {
            trigger.addPlaceholder(NamedValue(placeholder.id, placeholder.getValue(this)))
        }

        for (placeholder in runtime.topDamagers.generatePlaceholders(entity)) {
            trigger.addPlaceholder(placeholder)
        }
    }

    private fun fireStageChange(
        previousStage: DamageStage,
        stage: DamageStage?,
        stageNumber: Int,
        player: Player?
    ) {
        runtime.events.dispatch(EcoMobStageChangeEvent(this, previousStage, stage, stageNumber, player))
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

        // Untracking stays outside the guard: kill(removeTracking = false) leaves the
        // mob tracked on purpose, and a later despawn must still be able to drop it.
        if (removeTracking) {
            trackingRemovalCallback()
        }

        // On Folia the entity's task can retire on one thread while another cancels it,
        // so the handlers below can be reached twice for one removal.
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
