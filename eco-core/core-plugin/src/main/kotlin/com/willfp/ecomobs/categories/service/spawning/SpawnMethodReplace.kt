package com.willfp.ecomobs.categories.service.spawning

import com.willfp.ecomobs.api.mob.SpawnReason
import com.willfp.ecomobs.mobs.service.EcoMob
import org.bukkit.entity.EntityType
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.CreatureSpawnEvent
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.game.entity.Entities
import wiki.ecohub.math.randDouble

/** Replaces vanilla mobs of some types with mobs from the category, as they spawn. */
class SpawnMethodReplace(
    private val plugin: EcoPlugin,
    private val toReplace: Set<EntityType>,
    private val chance: Double,
    private val mobs: () -> List<EcoMob>
) : SpawnMethod(), Listener {
    override fun onStart() {
        plugin.eventManager.registerListener(this)
    }

    override fun onStop() {
        plugin.eventManager.unregisterListener(this)
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun handle(event: CreatureSpawnEvent) {
        // Ignore custom spawns
        if (event.spawnReason == CreatureSpawnEvent.SpawnReason.CUSTOM) {
            return
        }

        if (event.entityType !in toReplace) {
            return
        }

        if (Entities.isCustomEntity(event.entity)) {
            return
        }

        if (randDouble(0.0, 100.0) > chance) {
            return
        }

        val mob = mobs().randomOrNull() ?: return

        if (mob.spawn(event.entity.location, SpawnReason.NATURAL) != null) {
            event.entity.remove()
        }
    }
}
