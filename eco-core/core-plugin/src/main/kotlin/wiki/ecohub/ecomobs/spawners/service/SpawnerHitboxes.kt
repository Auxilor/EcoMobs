package wiki.ecohub.ecomobs.spawners.service

import org.bukkit.Location
import org.bukkit.World
import org.bukkit.entity.Entity
import org.bukkit.util.BoundingBox
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.floor

private const val EPSILON = 1.0E-7
private const val CHUNK_SHIFT = 4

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
 *
 * A box is shrunk a hair before it is checked, as vanilla does, so a mob stood exactly
 * on a floor or flush against a wall isn't counted as inside it. The blocks below the
 * box are checked too, as a fence or wall reaches half a block above its own cell. A
 * block in an unloaded chunk counts as in the way, as reading it would load the chunk.
 */
class SpawnerHitboxes(
    private val settings: SpawnerSettings
) {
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
        val size = HitboxSize(width = box.widthX.coerceAtLeast(box.widthZ), height = box.height)

        sizes.merge(mobId, size) { old, new ->
            HitboxSize(width = old.width.coerceAtLeast(new.width), height = old.height.coerceAtLeast(new.height))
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

        return isClearOfBlocks(
            location,
            BoundingBox(
                location.x - half, location.y, location.z - half,
                location.x + half, location.y + size.height, location.z + half
            )
        )
    }

    /**
     * Whether [entity], just spawned as [mobId], can stay where it is, learning its size
     * on the way. One that doesn't fit is removed, along with any jockey parts spawned
     * with it. Null, a spawn another plugin cancelled, counts as kept, as that isn't a
     * lack of room.
     */
    fun keepIfFits(mobId: String, entity: Entity?): Boolean {
        if (entity == null || !settings.checkSpawnSpace) {
            return true
        }

        learn(mobId, entity)

        return fits(entity).also { fits ->
            if (!fits) {
                entity.removeJockeyParts()
                entity.remove()
            }
        }
    }

    /**
     * Whether [entity] is clear of every block where it stands.
     */
    fun fits(entity: Entity): Boolean = isClearOfBlocks(entity.location, entity.boundingBox)

    private fun isClearOfBlocks(location: Location, box: BoundingBox): Boolean {
        val world = location.world ?: return false
        val inner = box.clone().expand(-EPSILON)
        val zRange = floor(inner.minZ).toInt()..floor(inner.maxZ).toInt()

        return (floor(inner.minX).toInt()..floor(inner.maxX).toInt()).all { x ->
            zRange.all { z ->
                world.isChunkLoaded(x shr CHUNK_SHIFT, z shr CHUNK_SHIFT) && isColumnClear(world, x, z, inner)
            }
        }
    }

    private fun isColumnClear(world: World, x: Int, z: Int, box: BoundingBox): Boolean =
        (floor(box.minY).toInt() - 1..floor(box.maxY).toInt()).all { y ->
            val block = world.getBlockAt(x, y, z)

            block.isPassable ||
                !block.collisionShape.overlaps(box.clone().shift(-x.toDouble(), -y.toDouble(), -z.toDouble()))
        }
}

/**
 * The size of a mob's hitbox: [width] across, [height] tall.
 */
data class HitboxSize(
    val width: Double,
    val height: Double
)
