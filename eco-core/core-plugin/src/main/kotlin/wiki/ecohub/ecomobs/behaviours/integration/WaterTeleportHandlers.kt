package wiki.ecohub.ecomobs.behaviours.integration

import com.destroystokyo.paper.event.entity.EndermanEscapeEvent
import wiki.ecohub.ecomobs.behaviours.service.BehaviourSettings
import org.bukkit.Location
import org.bukkit.entity.Enderman
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityTeleportEvent

/**
 * Stops an enderman teleporting away from water, on Paper, which says why an enderman
 * is teleporting.
 *
 * Only registered on Paper: the event class doesn't exist on Spigot.
 */
class PaperWaterTeleportHandler(
    private val settings: BehaviourSettings
) : Listener {
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    fun handle(event: EndermanEscapeEvent) {
        if (event.reason != EndermanEscapeEvent.Reason.DROWN) {
            return
        }

        if (!settings.waterSensitivity.appliesTo(event.entityType)) {
            return
        }

        event.isCancelled = true
    }
}

/**
 * Stops an enderman teleporting away from water, on Spigot, which doesn't say why an
 * enderman is teleporting.
 *
 * Any teleport while the enderman is wet is cancelled instead: in water, or out in the
 * rain. That also holds back the teleports it would make for other reasons while wet -
 * dodging an arrow, getting away from a player - which Paper can tell apart and this
 * can't.
 *
 * `isInRain`: Whether rain is falling on [location]: a storm, and nothing overhead. Close enough
 * to vanilla's check, which also knows which biomes don't get rain.
 */
class SpigotWaterTeleportHandler(
    private val settings: BehaviourSettings
) : Listener {
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    fun handle(event: EntityTeleportEvent) {
        val enderman = event.entity as? Enderman ?: return

        if (settings.waterSensitivity.appliesTo(enderman.type) &&
            (enderman.isInWater || isInRain(enderman.location))
        ) {
            event.isCancelled = true
        }
    }

    private fun isInRain(location: Location): Boolean {
        val world = location.world

        return world != null && world.hasStorm() && world.getHighestBlockYAt(location) <= location.blockY
    }
}
