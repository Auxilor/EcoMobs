package wiki.ecohub.ecomobs.mobs.integration

import org.bukkit.entity.Mob
import org.bukkit.event.Cancellable
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityEvent
import org.bukkit.event.entity.EntityTransformEvent
import org.bukkit.event.entity.PigZapEvent
import org.bukkit.event.entity.SlimeSplitEvent
import wiki.ecohub.ecomobs.mobs.service.ecoMobId

/** Stops slimes splitting and mobs transforming, either of which would lose the EcoMob. */
class VanillaCompatibilityHandlers : Listener {
    @EventHandler
    fun handle(event: SlimeSplitEvent) {
        cancelForEcoMobs(event)
    }

    @EventHandler
    fun handle(event: EntityTransformEvent) {
        cancelForEcoMobs(event)
    }

    /** A pig hit by lightning has its own handler list, so it never reaches the [EntityTransformEvent] handler. */
    @EventHandler
    fun handle(event: PigZapEvent) {
        cancelForEcoMobs(event)
    }

    private fun <T> cancelForEcoMobs(event: T) where T : EntityEvent, T : Cancellable {
        val bukkitEntity = event.entity as? Mob ?: return
        if (bukkitEntity.ecoMobId != null) {
            event.isCancelled = true
        }
    }
}
