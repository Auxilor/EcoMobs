package wiki.ecohub.ecomobs.scheduled.integration

import wiki.ecohub.ecomobs.api.event.EcoMobDespawnEvent
import wiki.ecohub.ecomobs.mobs.service.EcoMob
import wiki.ecohub.ecomobs.mobs.service.MobService
import wiki.ecohub.ecomobs.scheduled.service.ScheduledPoint
import wiki.ecohub.ecomobs.scheduled.service.ScheduledSpawnState
import wiki.ecohub.ecomobs.scheduled.service.scheduledPoint
import wiki.ecohub.ecomobs.scheduled.service.scheduledPointOwner
import wiki.ecohub.ecomobs.scheduled.service.toMobPosition
import java.util.UUID
import java.util.logging.Level
import org.bukkit.entity.Mob
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDeathEvent
import org.bukkit.event.world.EntitiesLoadEvent
import org.bukkit.event.world.EntitiesUnloadEvent
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.core.plugin.startup.Prerequisite

/** Keeps scheduled points in step with the mobs that die, despawn, load and unload. */
class ScheduledSpawnHandler(
    private val plugin: EcoPlugin,
    private val mobs: MobService,
    private val state: ScheduledSpawnState
) : Listener {
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handle(event: EntityDeathEvent) {
        val mob = event.entity as? Mob ?: return
        free(mob.scheduledPoint ?: return, mob.uniqueId)
    }

    @EventHandler
    fun handle(event: EcoMobDespawnEvent) {
        val mob = event.mob.entity
        free(mob.scheduledPoint ?: return, mob.uniqueId)
    }

    /**
     * Runs before ChunkHandler untracks the mob, so the chunk the mob is leaving in is
     * recorded while the mob is still known to EcoMobs.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    fun handleUnload(event: EntitiesUnloadEvent) {
        for (mob in event.entities.filterIsInstance<Mob>()) {
            val key = mob.scheduledPoint ?: continue

            state.moved(key, mob.uniqueId, mob.location.toMobPosition())
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    fun handleLoad(event: EntitiesLoadEvent) {
        for (mob in event.entities.filterIsInstance<Mob>()) {
            val ecoMob = mobs.getMob(mob) ?: continue
            val point = findPoint(mob, ecoMob)
            val keep = point == null ||
                state.onLoad(point.key, mob.uniqueId, mob.location.toMobPosition(), point.maxAlive)

            if (!keep) {
                ecoMob.getLivingMob(mob)?.discard() ?: mob.remove()
            }
        }
    }

    private fun findPoint(mob: Mob, ecoMob: EcoMob): ScheduledPoint? {
        val key = mob.scheduledPoint ?: return null
        return ecoMob.scheduledSpawn?.run { points.firstOrNull { it.key == key } }
    }

    fun saveOnDisable() {
        runCatching {
            if (!Prerequisite.HAS_FOLIA.isMet) {
                for ((key, tracked) in state.tracked) {
                    val ecoMob = mobs.scheduledPointOwner(key) ?: continue

                    for (uuid in tracked.keys) {
                        val living = ecoMob.getLivingMob(uuid) ?: continue

                        state.moved(key, uuid, living.entity.location.toMobPosition())
                    }
                }
            }

            state.save()
        }.onFailure { exception ->
            plugin.logger.log(Level.WARNING, "Could not save scheduled spawns", exception)
        }
    }

    private fun free(key: String, uuid: UUID) {
        state.free(key, uuid, mobs.scheduledPointOwner(key)?.scheduledSpawn?.nextDue() ?: 0L)
    }
}
