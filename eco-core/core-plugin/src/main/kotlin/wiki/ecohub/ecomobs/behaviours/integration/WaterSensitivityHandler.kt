package wiki.ecohub.ecomobs.behaviours.integration

import wiki.ecohub.ecomobs.behaviours.service.BehaviourSettings
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageEvent

/**
 * Stops water hurting the mobs that normally can't stand it - endermen and blazes.
 *
 * Water, rain and bubble columns all hurt these mobs as drowning damage, which is what
 * is cancelled. An enderman teleports away from that damage even when it is cancelled,
 * which [PaperWaterTeleportHandler] or [SpigotWaterTeleportHandler] stops.
 */
class WaterSensitivityHandler(
    private val settings: BehaviourSettings
) : Listener {
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    fun handleDamage(event: EntityDamageEvent) {
        if (event.cause != EntityDamageEvent.DamageCause.DROWNING) {
            return
        }

        if (!settings.waterSensitivity.appliesTo(event.entityType)) {
            return
        }

        event.isCancelled = true
    }
}
