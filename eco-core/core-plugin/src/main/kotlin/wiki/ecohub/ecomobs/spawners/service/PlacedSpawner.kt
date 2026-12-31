package wiki.ecohub.ecomobs.spawners.service

import org.bukkit.Location

/**
 * A spawner EcoMobs tracks.
 *
 * Everything needed to describe the spawner is mirrored here, so anything that only
 * has to name it - holograms, the API - can do that without loading its chunk to read
 * the block state back.
 */
class PlacedSpawner(
    val location: Location,
    val animationId: String?,

    /**
     * The mob the spawner spawns, mirrored from its block state.
     */
    val mobId: String? = null,

    /**
     * How many spawners it stands in for, mirrored from its block state.
     */
    val stackSize: Int = 1
) {
    /** Ticks left until the next spawn attempt, or null before the first cycle. */
    @Volatile
    var spawnCooldown: Int? = null

    /**
     * The player range from the last spawn cycle, so the countdown doesn't have to read
     * the block state on every tick. Null before the first cycle.
     */
    @Volatile
    var playerRange: Int? = null
}
