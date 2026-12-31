package wiki.ecohub.ecomobs.spawners.service

import org.bukkit.Location
import org.bukkit.World

private const val HOLOGRAM_REACH = 8

/** Columns of tracked spawners, which are spawners sitting directly on top of each other. */
class SpawnerColumns(
    private val placed: PlacedSpawners
) {
    fun isTracked(world: World, x: Int, y: Int, z: Int): Boolean =
        placed[blockLocation(world, x, y, z)] != null

    /** The highest spawner of the column through [location], or null if nothing is tracked there. */
    fun topOf(location: Location): Location? {
        val world = location.world
        val x = location.blockX
        val z = location.blockZ

        if (world == null || !isTracked(world = world, x = x, y = location.blockY, z = z)) {
            return null
        }

        var top = location.blockY

        while (isTracked(world, x, top + 1, z)) {
            top++
        }

        return blockLocation(world, x, top, z)
    }

    /** The height of the lowest spawner in the column with its highest spawner at [top]. */
    fun bottomOf(top: Location): Int {
        val world = top.world ?: return top.blockY
        var bottom = top.blockY

        while (isTracked(world = world, x = top.blockX, y = bottom - 1, z = top.blockZ)) {
            bottom--
        }

        return bottom
    }

    /** The lowest spawner of the nearest column above [location] with only air between them. */
    fun nearestAbove(location: Location): Location? {
        val world = location.world ?: return null
        val x = location.blockX
        val z = location.blockZ
        val highest = (location.blockY + HOLOGRAM_REACH).coerceAtMost(world.maxHeight - 1)

        return (location.blockY + 1..highest)
            .firstOrNull { !world.getBlockAt(x, it, z).type.isAir }
            ?.takeIf { isTracked(world, x, it, z) }
            ?.let { blockLocation(world, x, it, z) }
    }

    /** The highest spawner of the nearest column below [location] with only air between them. */
    fun nearestBelow(location: Location): Location? {
        val world = location.world ?: return null
        val x = location.blockX
        val z = location.blockZ
        val lowest = (location.blockY - HOLOGRAM_REACH).coerceAtLeast(world.minHeight)

        return (location.blockY - 1 downTo lowest)
            .firstOrNull { !world.getBlockAt(x, it, z).type.isAir }
            ?.takeIf { isTracked(world, x, it, z) }
            ?.let { blockLocation(world, x, it, z) }
    }

    /**
     * The columns that a change to the block at [location] could affect: the one directly below it,
     * and the nearest one above it through open air.
     */
    fun around(location: Location): List<Location> {
        val chunkX = location.blockX shr 4
        val chunkZ = location.blockZ shr 4
        val isNearSpawners = location.world?.let { placed.inChunk(world = it, chunkX = chunkX, chunkZ = chunkZ) }
            .orEmpty()
            .isNotEmpty()

        if (!isNearSpawners) {
            return emptyList()
        }

        val below = location.clone().subtract(0.0, 1.0, 0.0).takeIf { placed[it] != null }

        return listOfNotNull(below, nearestAbove(location))
    }
}

internal fun blockLocation(world: World, x: Int, y: Int, z: Int) =
    Location(world, x.toDouble(), y.toDouble(), z.toDouble())
