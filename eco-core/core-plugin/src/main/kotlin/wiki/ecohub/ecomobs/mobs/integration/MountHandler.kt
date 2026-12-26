package wiki.ecohub.ecomobs.mobs.integration

import wiki.ecohub.ecomobs.mobs.service.MobService
import org.bukkit.entity.Mob
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityMountEvent

/** Stops mobs that cannot mount from mounting. */
class MountHandler(
    private val mobs: MobService
) : Listener {
    @EventHandler(
        ignoreCancelled = true
    )
    fun handle(event: EntityMountEvent) {
        val bukkitEntity = event.entity as? Mob ?: return
        val mob = mobs.getMob(bukkitEntity) ?: return

        if (!mob.canMount) {
            event.isCancelled = true
        }
    }
}
