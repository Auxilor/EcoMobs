package com.willfp.ecomobs.behaviours.integration

import com.willfp.ecomobs.behaviours.service.BehaviourSettings
import com.willfp.ecomobs.spawners.service.entityFromSpawnerKey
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
        if (event.javaClass != EntityCombustEvent::class.java) {
            return
        }

        if (!settings.sunlightBurning.appliesTo(event.entityType)) {
            return
        }

        if (settings.sunlightSpawnerMobsOnly &&
            !event.entity.persistentDataContainer.has(entityFromSpawnerKey, PersistentDataType.BYTE)
        ) {
            return
        }

        event.isCancelled = true
    }
}
