package com.willfp.ecomobs.spawner

import org.bukkit.Location
import org.bukkit.entity.Entity
import org.bukkit.util.BoundingBox
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.floor
import kotlin.math.max

/**
 * How big a spawner mob is, so a spawn spot can be checked against the whole of the mob
 * rather than the one or two blocks at its feet.
 *
 * There's no API to ask how big an entity type is before one exists, so the size is
 * learned from the mobs spawners put out, per mob ID: an EcoMob can be scaled, and a
 * baby is smaller than its adult. The largest seen is kept, so a baby spawning first
 * doesn't let the adults after it into gaps they don't fit.
 *
 * Without this an iron golem, 1.4 blocks wide, spawns with its sides in the blocks next
 * to it, and an enderman, near 3 blocks tall, spawns with its head in the ceiling.
 */
object SpawnerHitboxes {
    private val sizes = ConcurrentHashMap<String, HitboxSize>()

    /**
     * The largest [mobId] has been seen at, or null before one has spawned.
     */
    operator fun get(mobId: String): HitboxSize? = sizes[mobId]

    /**
     * Takes note of how big [entity], spawned as [mobId], is.
     */
    fun learn(mobId: String, entity: Entity) {
        val box = entity.boundingBox
        val size = HitboxSize(max(box.widthX, box.widthZ), box.height)

        sizes.merge(mobId, size) { old, new ->
            HitboxSize(max(old.width, new.width), max(old.height, new.height))
        }
    }

    /**
     * Forgets every size, so a config change to a mob's scale is picked up.
     */
    fun clear() {
        sizes.clear()
    }

    /**
     * Whether a mob of [size] standing at [location] would be clear of every block.
     */
    fun fits(location: Location, size: HitboxSize): Boolean {
        val half = size.width / 2

        return isClear(
            location,
            BoundingBox(
                location.x - half, location.y, location.z - half,
                location.x + half, location.y + size.height, location.z + half
            )
        )
    }

    /**
     * Whether [entity] is clear of every block where it stands.
     */
    fun fits(entity: Entity): Boolean = isClear(entity.location, entity.boundingBox)

    /**
     * Whether [box] is clear of the collision shape of every block it reaches into.
     *
     * Shrunk a hair first, as vanilla does, so a mob stood exactly on a floor or flush
     * against a wall isn't counted as inside it. A block in an unloaded chunk counts as
     * in the way, as reading it would load the chunk.
     */
    private fun isClear(location: Location, box: BoundingBox): Boolean {
        val world = location.world ?: return false
        val inner = box.clone().expand(-EPSILON)

        for (x in floor(inner.minX).toInt()..floor(inner.maxX).toInt()) {
            for (z in floor(inner.minZ).toInt()..floor(inner.maxZ).toInt()) {
                if (!world.isChunkLoaded(x shr 4, z shr 4)) {
                    return false
                }

                for (y in floor(inner.minY).toInt()..floor(inner.maxY).toInt()) {
                    val block = world.getBlockAt(x, y, z)

                    if (block.isPassable) {
                        continue
                    }

                    // The shape is relative to the block's own corner.
                    val relative = inner.clone().shift(-x.toDouble(), -y.toDouble(), -z.toDouble())

                    if (block.collisionShape.overlaps(relative)) {
                        return false
                    }
                }
            }
        }

        return true
    }

    private const val EPSILON = 1.0E-7
}

/**
 * The size of a mob's hitbox: [width] across, [height] tall.
 */
data class HitboxSize(
    val width: Double,
    val height: Double
)
