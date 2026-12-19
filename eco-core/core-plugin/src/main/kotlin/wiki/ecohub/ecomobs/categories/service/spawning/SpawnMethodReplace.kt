package wiki.ecohub.ecomobs.categories.service.spawning

import wiki.ecohub.ecomobs.api.mob.SpawnReason
import wiki.ecohub.ecomobs.mobs.service.EcoMob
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
        val replaceable = event.spawnReason != CreatureSpawnEvent.SpawnReason.CUSTOM &&
            event.entityType in toReplace &&
            !Entities.isCustomEntity(event.entity)
        val mob = if (replaceable && randDouble(min = 0.0, max = 100.0) <= chance) mobs().randomOrNull() else null

        if (mob?.spawn(event.entity.location, SpawnReason.NATURAL) != null) {
            event.entity.remove()
        }
    }
}
