package wiki.ecohub.ecomobs.spawners.service

import wiki.ecohub.ecomobs.spawners.ui.SpawnerHolograms
import org.bukkit.Material
import wiki.ecohub.core.scheduler.EcoTask
import wiki.ecohub.game.world.isInLoadedChunk
import wiki.ecohub.game.world.runOwnedAt

/**
 * Ticks every spawner in place of the server.
 *
 * The requirements the server used to apply - light, room, the nearby cap - are applied
 * by [SpawnerChecks] instead, so one loop covers EcoMobs spawners and vanilla ones alike.
 *
 * In `tickSpawners`: Spawning reads the spawner's block state and puts mobs into the world, so each
 * chunk's spawners are ticked on the region that owns them.
 *
 * `tickOrForget`: Commands and world edits remove spawners without an event, so one whose block is
 * gone stops being tracked here, and its text goes with it.
 */
class SpawnerSpawnLoop(
    private val context: SpawnerContext,
    private val placed: PlacedSpawners,
    private val holograms: SpawnerHolograms,
    private val cycle: SpawnerCycle
) {
    private var task: EcoTask? = null

    fun start() {
        stop()

        val rate = context.settings.tickRate

        task = context.plugin.scheduler.global().runTimer(rate, rate) {
            tickSpawners(rate.toInt())
        }
    }

    fun stop() {
        task?.cancel()
        task = null
    }

    private fun tickSpawners(elapsed: Int) {
        placed.forEachChunk { world, chunkX, chunkZ, spawners ->
            world.runOwnedAt(chunkX = chunkX, chunkZ = chunkZ, plugin = context.plugin) {
                spawners.filter { it.location.isInLoadedChunk }.forEach { tickOrForget(it, elapsed) }
            }
        }
    }

    private fun tickOrForget(spawner: PlacedSpawner, elapsed: Int) {
        if (spawner.location.block.type == Material.SPAWNER) {
            cycle.tickSpawning(spawner, elapsed)
        } else {
            placed.remove(spawner.location)
            holograms.refresh(spawner.location)
        }
    }
}
