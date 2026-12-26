package wiki.ecohub.ecomobs.mobs.service

import wiki.ecohub.ecomobs.api.event.EcoMobDropsEvent
import wiki.ecohub.ecomobs.api.event.EcoMobPreSpawnEvent
import wiki.ecohub.ecomobs.api.event.EcoMobSpawnEvent
import wiki.ecohub.ecomobs.api.mob.EcoMob as EcoMobApi
import wiki.ecohub.ecomobs.api.mob.SpawnReason
import wiki.ecohub.ecomobs.api.mob.SpawnTotem
import wiki.ecohub.ecomobs.api.schedule.ScheduledPoint as ScheduledPointApi
import wiki.ecohub.ecomobs.categories.service.MobCategory
import wiki.ecohub.ecomobs.eggs.service.SpawnEgg
import wiki.ecohub.ecomobs.mobs.integration.events.MobEvent
import wiki.ecohub.ecomobs.mobs.integration.thirdparty.MobIntegration
import wiki.ecohub.ecomobs.mobs.ui.TickHandlerBossBar
import wiki.ecohub.ecomobs.mobs.ui.TickHandlerDisplayName
import wiki.ecohub.ecomobs.scheduled.service.ScheduledSpawn
import wiki.ecohub.ecomobs.stages.service.DamageStage
import wiki.ecohub.ecomobs.stages.service.TickHandlerDamageStages
import wiki.ecohub.ecomobs.totems.service.SpawnTotemOptions
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import org.bukkit.Location
import org.bukkit.entity.Mob
import org.bukkit.entity.Player
import org.bukkit.event.entity.EntityDamageEvent.DamageCause
import org.bukkit.inventory.ItemStack
import wiki.ecohub.config.Config
import wiki.ecohub.game.entity.ai.EntityController
import wiki.ecohub.rules.condition.emptyConditionList
import wiki.ecohub.rules.effect.EffectList
import wiki.ecohub.rules.holder.Holder
import wiki.ecohub.rules.trigger.DispatchedTrigger

/**
 * A configured mob, and every mob of its type alive in the world.
 *
 * In `createLivingMob`: Only remove this instance, in case the mob has since been restored.
 */
class EcoMob(
    private val definition: MobDefinition,
    val runtime: MobRuntime
) : EcoMobApi {
    // Concurrent: mobs are spawned, restored and removed from every region thread.
    private val trackedMobs = ConcurrentHashMap<UUID, LivingMob>()

    override val id: String
        get() = definition.id

    override val category: MobCategory
        get() = definition.spawning.category

    override val canMount: Boolean
        get() = definition.combat.canMount

    override val lifespan: Int
        get() = definition.spawning.lifespan

    override val damageStages: List<DamageStage>
        get() = definition.combat.damageStages

    override val rawDisplayName: String
        get() = definition.body.rawDisplayName

    override val totem: SpawnTotem?
        get() = definition.spawning.totem?.totem

    /** The first token of the mob lookup string, e.g. "zombie" from "zombie attack-damage:90". */
    val baseMobId: String
        get() = definition.body.baseMobId

    /** Whether the mob lookup string asks for a baby, e.g. "zombie baby". */
    val isBabyByConfig: Boolean
        get() = definition.body.isBabyByConfig

    val spawnEgg: SpawnEgg?
        get() = definition.spawning.spawnEgg

    val totemOptions: SpawnTotemOptions?
        get() = definition.spawning.totem

    val scheduledSpawn: ScheduledSpawn?
        get() = definition.spawning.scheduled

    override val spawnEggItem: ItemStack?
        get() = spawnEgg?.itemStack

    override val scheduledPoints: List<ScheduledPointApi>
        get() = scheduledSpawn?.points.orEmpty().map { it.toApi() }

    val drops: MobDrops
        get() = definition.drops

    val entityHolder: Holder = object : Holder {
        override val id = runtime.plugin.createNamespacedKey(definition.id)

        override val effects: EffectList = definition.behaviour.permanentEffects

        override val conditions = emptyConditionList()
    }

    override val livingMobs: Collection<LivingMob>
        get() = trackedMobs.values.toList()

    fun getIntegrationConfig(integration: MobIntegration): Config =
        definition.behaviour.integrations.getSubsection(integration.configKey)

    override fun getDamageModifier(cause: DamageCause): Double =
        definition.combat.damageModifiers[cause] ?: 1.0

    override fun spawnDrops(location: Location, player: Player?) {
        val drops = definition.drops
        val dropsEvent = EcoMobDropsEvent(this, location, player, drops.roll(player), drops.experience)

        if (!runtime.events.dispatch(dropsEvent)) {
            return
        }

        drops.give(location, player, dropsEvent.drops, dropsEvent.experience)
    }

    /** If the mob has effects to run for [event]. */
    fun hasEffects(event: MobEvent): Boolean = event in definition.behaviour.eventEffects

    fun handleEvent(event: MobEvent, trigger: DispatchedTrigger) {
        definition.behaviour.eventEffects[event]?.trigger(trigger)
    }

    /** Restores mobs that missed their load event, e.g. chunks loaded before the plugin enabled. */
    override fun getLivingMob(mob: Mob): LivingMob? =
        trackedMobs[mob.uniqueId] ?: if (!mob.isDead && mob.ecoMobId == id) restore(mob) else null

    override fun getLivingMob(uuid: UUID): LivingMob? = trackedMobs[uuid]

    override fun spawn(location: Location, reason: SpawnReason): LivingMob? {
        if (!runtime.events.dispatch(EcoMobPreSpawnEvent(this, reason))) {
            return null
        }

        val spawned = definition.body.baseMob.spawn(location)
        val entity = spawned as? Mob ?: run {
            spawned.remove()
            error("Base entity must be a mob!")
        }

        return if (entity.isValid) {
            startTracking(entity, reason)
        } else {
            entity.remove()
            null
        }
    }

    private fun startTracking(entity: Mob, reason: SpawnReason): LivingMob {
        entity.setEcoMobId(id)

        val livingMob = createLivingMob(entity)

        livingMob.stageTracker?.start()

        runtime.events.dispatch(EcoMobSpawnEvent(livingMob, reason))

        trackedMobs[entity.uniqueId] = livingMob
        livingMob.startTicking()
        return livingMob
    }

    /**
     * Resume a mob whose entity was loaded back in, e.g. after its chunk unloaded.
     *
     * Tracking outlived the old entity, e.g. an unload was missed.
     *
     * Two region threads can reach here for the same entity, e.g. a chunk load on
     * one side of a region border and a nearby-mob lookup on the other. The loser
     * drops its instance rather than leaving a second ticker on the same mob.
     */
    fun restore(entity: Mob): LivingMob {
        val existing = trackedMobs[entity.uniqueId]

        if (existing != null && existing.entity === entity) {
            return existing
        }

        existing?.unload()

        val livingMob = createLivingMob(entity)
        livingMob.loadState()

        val raced = trackedMobs.putIfAbsent(entity.uniqueId, livingMob)

        if (raced == null) {
            livingMob.startTicking()
        }

        return raced ?: livingMob
    }

    private fun createLivingMob(entity: Mob): LivingMob {
        val controller = EntityController.getFor(entity)
        val ai = definition.body.ai

        if (ai.clearsGoals) {
            controller.clearAllGoals()
        }

        for (goal in ai.targetGoals) {
            controller.addGoal(goal)
        }

        for (goal in ai.entityGoals) {
            controller.addGoal(goal)
        }

        lateinit var livingMob: LivingMob
        livingMob = LivingMob(this, entity, runtime) {
            trackedMobs.remove(entity.uniqueId, livingMob)
        }

        for ((slot, item) in definition.body.equipment) {
            @Suppress("UNNECESSARY_SAFE_CALL")
            entity.equipment?.setItem(slot, item?.getItem())
        }

        definition.combat.bossBar?.let {
            livingMob.addTickHandler(TickHandlerBossBar(runtime.plugin, rawDisplayName, it))
        }

        category.applyToMob(livingMob)

        livingMob.addTickHandler(TickHandlerDisplayName())
        livingMob.addTickHandler(TickHandlerLifespan(runtime.events))

        if (usesDamageStages) {
            livingMob.addTickHandler(TickHandlerDamageStages())
        }

        return livingMob
    }
}
