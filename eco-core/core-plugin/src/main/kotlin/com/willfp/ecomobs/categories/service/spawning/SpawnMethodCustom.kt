package com.willfp.ecomobs.categories.service.spawning

import com.willfp.ecomobs.api.mob.SpawnReason
import com.willfp.ecomobs.categories.model.SpawnPointType
import com.willfp.ecomobs.mobs.service.EcoMob
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import wiki.ecohub.core.scheduler.EcoTask
import wiki.ecohub.game.entity.runOwned
import wiki.ecohub.game.world.toDispatcher
import wiki.ecohub.math.randDouble
import wiki.ecohub.rules.condition.ConditionList
import wiki.ecohub.rules.holder.EmptyProvidedHolder

/** Spawns mobs from the category at points found around each player, on a timer. */
class SpawnMethodCustom(
    private val context: SpawningContext,
    private val spawnTypes: Set<SpawnPointType>,
    private val conditions: ConditionList,
    private val chance: Double,
    private val mobs: () -> List<EcoMob>
) : SpawnMethod() {
    private var task: EcoTask? = null

    override fun onStart() {
        val spawnRate = context.settings().spawnRate

        task = context.plugin.scheduler.global().runTimer(spawnRate, spawnRate) {
            tick()
        }
    }

    override fun onStop() {
        task?.cancel()
    }

    private fun tick() {
        for (player in Bukkit.getOnlinePlayers()) {
            // Spawn points are found by scanning the blocks around the player, and
            // the mobs then go into the world there, so the whole pass runs on the
            // player's own region rather than the global one.
            player.runOwned(context.plugin) {
                tickPlayer(player)
            }
        }
    }

    private fun tickPlayer(player: Player) {
        for (point in context.spawnPoints.pointsAround(player).filter { it.type in spawnTypes }) {
            if (randDouble(0.0, 100.0) > chance) {
                continue
            }

            if (!conditions.areMet(point.location.toDispatcher(), EmptyProvidedHolder)) {
                continue
            }

            val mob = mobs().randomOrNull() ?: continue

            point.spawn(mob, SpawnReason.NATURAL)
        }
    }
}
