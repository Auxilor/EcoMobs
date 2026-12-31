package wiki.ecohub.ecomobs.mobs.integration

import wiki.ecohub.ecomobs.mobs.service.MobService
import org.bukkit.entity.Mob
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.world.EntitiesLoadEvent
import org.bukkit.event.world.EntitiesUnloadEvent

/** Stops tracking mobs as their chunks unload, and picks them back up as they load. */
class ChunkHandler(
    private val mobs: MobService
) : Listener {
    @EventHandler
    fun handle(event: EntitiesUnloadEvent) {
        for (entity in event.entities) {
            (entity as? Mob)
                ?.let { mobs.getMob(it)?.getLivingMob(it.uniqueId) }
                ?.unload()
        }
    }

    /**
     * Restores the mob if it isn't already tracked.
     */
    @EventHandler
    fun handle(event: EntitiesLoadEvent) {
        for (entity in event.entities) {
            val bukkitMob = entity as? Mob ?: continue
            mobs.getLivingMob(bukkitMob)
        }
    }
}
