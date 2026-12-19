package wiki.ecohub.ecomobs.mobs.integration

import wiki.ecohub.ecomobs.mobs.service.ecoMobId
import org.bukkit.entity.Mob
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityTransformEvent
import org.bukkit.event.entity.SlimeSplitEvent

/** Stops slimes splitting and mobs transforming, either of which would lose the EcoMob. */
class VanillaCompatibilityHandlers : Listener {
    @EventHandler
    fun handle(event: SlimeSplitEvent) {
        if (event.entity.ecoMobId != null) {
            event.isCancelled = true
        }
    }

    @EventHandler
    fun handle(event: EntityTransformEvent) {
        val bukkitEntity = event.entity as? Mob ?: return
        if (bukkitEntity.ecoMobId != null) {
            event.isCancelled = true
        }
    }
}
