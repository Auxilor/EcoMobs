package com.willfp.ecomobs.categories.service.spawning

import com.willfp.ecomobs.categories.model.CustomSpawningSettings
import com.willfp.ecomobs.categories.model.Int3
import com.willfp.ecomobs.categories.model.SpawnPointType
import java.time.Duration
import java.util.UUID
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.World
import org.bukkit.block.data.Waterlogged
import org.bukkit.entity.Mob
import org.bukkit.entity.Player
import wiki.ecohub.data.cache.EcoCache

/** Finds places around players where mobs can spawn naturally. */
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

        for (i in 1..current.maxPoints) {
            val point = generateAroundLocation(location) ?: continue
            points.add(point)
        }

        return points
    }

    private fun generateAroundLocation(location: Location): SpawnPoint? {
        val radius = settings().radius
        val world = location.world ?: return null

        val bottomCorner = Int3(
            location.x.toInt() - radius,
            location.y.toInt() - radius,
            location.z.toInt() - radius
        )

        val topCorner = Int3(
            location.x.toInt() + radius,
            location.y.toInt() + radius,
            location.z.toInt() + radius
        )

        return generateInBox(world, bottomCorner, topCorner)
    }

    private fun generateInBox(world: World, corner1: Int3, corner2: Int3): SpawnPoint? {
        var attempts = 0
        val iterator = (corner1..corner2).randomIterator()

        val maxAttempts = settings().maxAttempts

        while (attempts < maxAttempts) {
            attempts++
            val (x, y, z) = iterator.next()

            val block = world.getBlockAt(x, y, z)
            val blockAbove = world.getBlockAt(x, y + 1, z)
            val blockBelow = world.getBlockAt(x, y - 1, z)

            if (blockAbove.type.isSolid) {
                continue
            }

            // Handle land with a massive boolean expression
            if (
                block.isPassable &&
                !block.isLiquid && block.blockData !is Waterlogged &&
                blockAbove.isPassable &&
                !blockAbove.isLiquid && blockAbove.blockData !is Waterlogged &&
                blockBelow.type.isSolid
            ) {
                return SpawnPoint(block.location.add(0.5, 0.5, 0.5), SpawnPointType.LAND)
            }

            // Handle water
            if (block.type == Material.WATER && blockAbove.type == Material.WATER) {
                return SpawnPoint(block.location.add(0.5, 0.5, 0.5), SpawnPointType.WATER)
            }
        }

        return null
    }
}
