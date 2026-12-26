package wiki.ecohub.ecomobs.categories.service.spawning

import wiki.ecohub.ecomobs.categories.model.CustomSpawningSettings
import wiki.ecohub.ecomobs.categories.model.Int3
import wiki.ecohub.ecomobs.categories.model.SpawnPointType
import java.time.Duration
import java.util.UUID
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.World
import org.bukkit.block.Block
import org.bukkit.block.data.Waterlogged
import org.bukkit.entity.Mob
import org.bukkit.entity.Player
import wiki.ecohub.data.cache.EcoCache

private const val BLOCK_CENTRE = 0.5

/**
 * Finds places around players where mobs can spawn naturally.
 *
 * In `generateInBox`: Handle land with a massive boolean expression
 */
class SpawnPointGenerator(
    private val settings: () -> CustomSpawningSettings
) {
    private val cache = EcoCache.builder<UUID, Set<SpawnPoint>>()
        .expireAfterWrite(Duration.ofSeconds(2))
        .build()

    /** The spawn points around [player], found again at most every two seconds. */
    fun pointsAround(player: Player): Set<SpawnPoint> =
        cache.get(player.uniqueId) { generate(player.location) }

    fun generate(location: Location): Set<SpawnPoint> {
        val current = settings()
        val radius = current.radius
        val points = mutableSetOf<SpawnPoint>()

        val mobsAroundPlayer = location.world
            .getNearbyEntities(location, radius.toDouble(), radius.toDouble(), radius.toDouble())
            .filterIsInstance<Mob>()
            .size

        if (mobsAroundPlayer >= current.maxMobs) {
            return points
        }

        repeat(current.maxPoints) {
            generateAroundLocation(location)?.let { point -> points.add(point) }
        }

        return points
    }

    private fun generateAroundLocation(location: Location): SpawnPoint? {
        val radius = settings().radius
        val world = location.world ?: return null

        val bottomCorner = Int3(
            x = location.x.toInt() - radius,
            y = location.y.toInt() - radius,
            z = location.z.toInt() - radius
        )

        val topCorner = Int3(
            x = location.x.toInt() + radius,
            y = location.y.toInt() + radius,
            z = location.z.toInt() + radius
        )

        return generateInBox(world = world, corner1 = bottomCorner, corner2 = topCorner)
    }

    private fun generateInBox(world: World, corner1: Int3, corner2: Int3): SpawnPoint? {
        var attempts = 0
        val iterator = (corner1..corner2).randomIterator()

        val maxAttempts = settings().maxAttempts

        var point: SpawnPoint? = null

        while (point == null && attempts < maxAttempts) {
            attempts++
            point = spawnPointAt(world, iterator.next())
        }

        return point
    }

    private fun spawnPointAt(world: World, position: Int3): SpawnPoint? {
        val (x, y, z) = position
        val block = world.getBlockAt(x, y, z)
        val blockAbove = world.getBlockAt(x, y + 1, z)
        val blockBelow = world.getBlockAt(x, y - 1, z)

        val type = when {
            blockAbove.type.isSolid -> null
            isOpen(block) && isOpen(blockAbove) && blockBelow.type.isSolid -> SpawnPointType.LAND
            block.type == Material.WATER && blockAbove.type == Material.WATER -> SpawnPointType.WATER
            else -> null
        }

        return type?.let { SpawnPoint(block.location.add(BLOCK_CENTRE, BLOCK_CENTRE, BLOCK_CENTRE), it) }
    }

    private fun isOpen(block: Block): Boolean =
        block.isPassable && !block.isLiquid && block.blockData !is Waterlogged
}
