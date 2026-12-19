package wiki.ecohub.ecomobs.spawners.service

import kotlin.random.Random
import org.bukkit.Location
import org.bukkit.entity.Entity
import org.bukkit.entity.EntityType

private const val CHUNK_SHIFT = 4

/**
 * Picks where a spawner's mobs go.
 *
 * In `findSpawnLocation`: A spawner on a chunk border can pick a spot in the unloaded chunk next
 * door, and reading its block would load it on the spot.
 *
 * `spawnWhereItFits`: Spawns where [findSpawnLocation] picks, and gives a mob that turns out not to
 * fit one more spot before the attempt counts as blocked.
 *
 * `findSpawnLocation`: Somewhere within [spawnRange] that [type] can spawn, or null if nothing tried works.
 *
 * `randomSpawnLocation`: Vanilla's spawn offset: anywhere in the spawn range horizontally, and up to
 * [SpawnerSettings.verticalRange] blocks either side of the spawner vertically.
 */
class SpawnerPlacement(
    private val context: SpawnerContext,
    private val checks: SpawnerChecks
) {
    fun spawnWhereItFits(
        location: Location,
        mobId: String,
        spawnRange: Int,
        type: EntityType?,
        spawn: (Location) -> Entity?
    ): Boolean {
        val hitboxes = context.hitboxes
        val first = findSpawnLocation(location, spawnRange, type, mobId) ?: return false

        return hitboxes.keepIfFits(mobId, spawn(first)) ||
            findSpawnLocation(location, spawnRange, type, mobId)
                ?.let { retry -> hitboxes.keepIfFits(mobId, spawn(retry)) } == true
    }

    private fun findSpawnLocation(location: Location, spawnRange: Int, type: EntityType?, mobId: String): Location? {
        val world = location.world ?: return null
        val size = context.hitboxes[mobId]
        var found: Location? = null
        var attempts = 0

        while (found == null && attempts < context.settings.spawnAttempts) {
            attempts++
            val candidate = randomSpawnLocation(location, spawnRange)
            val isLoaded = world.isChunkLoaded(candidate.blockX shr CHUNK_SHIFT, candidate.blockZ shr CHUNK_SHIFT)

            if (isLoaded && checks.canSpawnAt(candidate, type, size)) {
                found = candidate
            }
        }

        return found
    }

    private fun randomSpawnLocation(location: Location, spawnRange: Int): Location {
        val vertical = context.settings.verticalRange

        val x = location.x + 0.5 + (Random.nextDouble() - Random.nextDouble()) * spawnRange
        val y = location.y + Random.nextInt(from = -vertical, until = vertical + 1)
        val z = location.z + 0.5 + (Random.nextDouble() - Random.nextDouble()) * spawnRange

        return Location(location.world, x, y, z)
    }
}
