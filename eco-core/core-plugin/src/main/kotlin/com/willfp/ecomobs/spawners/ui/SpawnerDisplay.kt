package com.willfp.ecomobs.spawners.ui

import com.willfp.ecomobs.spawners.service.PlacedSpawners
import com.willfp.ecomobs.spawners.service.SpawnerContext
import com.willfp.ecomobs.spawners.service.SpawnerCycle
import com.willfp.ecomobs.spawners.service.spawner
import org.bukkit.Bukkit
import wiki.ecohub.core.scheduler.EcoTask
import wiki.ecohub.game.entity.runOwned
import wiki.ecohub.game.world.isInLoadedChunk
import wiki.ecohub.game.world.runOwnedAt

private const val LOOK_AT_RATE = 5

/** Plays spawner animations, and shows look-at-only holograms to whoever is looking. */
class SpawnerDisplay(
    private val context: SpawnerContext,
    private val placed: PlacedSpawners,
    private val holograms: SpawnerHolograms,
    private val cycle: SpawnerCycle
) {
    private var tick = 0
    private var task: EcoTask? = null

    fun start() {
        task?.cancel()
        tick = 0
        task = context.plugin.scheduler.global().runTimer(1, 1) { tickSpawners() }
    }

    fun stop() {
        task?.cancel()
        task = null
    }

    private fun tickSpawners() {
        val currentTick = tick

        // Particles touch the world, so each chunk's spawners are ticked on the region
        // that owns them rather than from the global one.
        placed.forEachChunk { world, chunkX, chunkZ, spawners ->
            world.runOwnedAt(chunkX = chunkX, chunkZ = chunkZ, plugin = context.plugin) {
                for (spawner in spawners) {
                    if (!spawner.location.isInLoadedChunk) {
                        continue
                    }

                    cycle.tickAnimation(spawner, currentTick)
                }
            }
        }

        if (tick % LOOK_AT_RATE == 0) {
            tickLookAt()
        }

        tick++
    }

    /**
     * A look-at-only hologram is hidden from everyone, and shown to a player only while
     * they're aimed at the column it belongs to.
     */
    private fun tickLookAt() {
        if (!context.stackSettings.enabled ||
            !context.stackSettings.hologramEnabled ||
            !context.stackSettings.lookAtOnly
        ) {
            return
        }

        for (player in Bukkit.getOnlinePlayers()) {
            // The ray trace touches the world around the player, so it's run on their
            // own region rather than from the global one.
            player.runOwned(context.plugin) {
                holograms.updateLookAt(player)
            }
        }
    }
}
