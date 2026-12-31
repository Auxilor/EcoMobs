package wiki.ecohub.ecomobs.behaviours.integration

import wiki.ecohub.ecomobs.behaviours.service.BehaviourSettings
import wiki.ecohub.ecomobs.spawners.service.entityFromSpawnerKey
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityCombustEvent
import org.bukkit.persistence.PersistentDataType

/**
 * Stops undead mobs catching fire in daylight.
 *
 * Sunlight sets a mob alight with a plain [EntityCombustEvent]. Lava, fire, fire aspect
 * and flaming arrows each fire one of its subclasses instead, so only the exact class is
 * cancelled and a zombie still burns in lava.
 *
 * With `sunlight-burning.spawner-mobs-only`, only mobs from spawners are kept from burning.
 */
class SunlightBurningHandler(
    private val settings: BehaviourSettings
) : Listener {
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    fun handle(event: EntityCombustEvent) {
        val isSunlight = event.javaClass == EntityCombustEvent::class.java
        val isCovered = isSunlight && settings.sunlightBurning.appliesTo(event.entityType) &&
            (!settings.sunlightSpawnerMobsOnly ||
                event.entity.persistentDataContainer.has(entityFromSpawnerKey, PersistentDataType.BYTE))

        if (isCovered) {
            event.isCancelled = true
        }
    }
}
