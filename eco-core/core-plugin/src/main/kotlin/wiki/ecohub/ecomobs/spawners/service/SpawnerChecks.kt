package wiki.ecohub.ecomobs.spawners.service

import wiki.ecohub.ecomobs.mobs.service.ecoMobId
import wiki.ecohub.ecomobs.stacking.service.stack
import org.bukkit.Location
import org.bukkit.block.Block
import org.bukkit.block.BlockFace
import org.bukkit.entity.Entity
import org.bukkit.entity.EntityType
import org.bukkit.entity.Mob
import org.bukkit.entity.Monster

private const val NEARBY_CHECK_HEIGHT = 4.0

/**
 * The requirements a spawner spawn has to meet, which EcoMobs applies itself now that
 * it ticks every spawner in place of the server.
 *
 * A vanilla spawner runs a relaxed version of the ordinary spawn check: the mob still
 * needs room and still has to obey its own light rule, but the surface requirement that
 * natural spawning has is dropped, which is why spawner mobs can appear mid-air.
 *
 * In `isDarkEnoughFor`: Nether and end monsters spawn in any light, so by default only the overworld's
 * mobs are held to darkness.
 *
 * In `isDarkEnoughFor`: lightLevel is the brightness vanilla's darkness check reads: sky light dimmed
 * for the time of day, and block light, whichever is higher. lightFromSky is
 * the raw sky light, which is 15 under open sky at midnight as well as noon, and
 * so would hold every outdoor spawner off forever.
 *
 * `mobMatcher`: Whether an entity is what a spawner set to [mobId] spawns: that EcoMob, or for a
 * plain entity type, any entity of that type. Null when [mobId] is neither.
 *
 * `needsDarkness`: Whether [type] is one of the mobs that only spawns in the dark. Animals, villagers
 * and the rest ignore light entirely, as they do from a vanilla spawner.
 */
class SpawnerChecks(
    private val context: SpawnerContext
) {
    /**
     * Whether the spawner at [block] is switched off by redstone.
     */
    fun isDeactivatedByRedstone(block: Block): Boolean =
        context.settings.redstoneDeactivates && (block.isBlockPowered || block.isBlockIndirectlyPowered)

    /**
     * Whether [location] is somewhere [type] can spawn.
     *
     * [type] is null for a mob that can't be resolved to an entity type, in which case
     * only the checks that don't depend on what is spawning are applied.
     *
     * [size] is how big the mob is, if that's known yet. With it the room check covers
     * the mob's whole hitbox; without it, only the block column at its feet.
     */
    fun canSpawnAt(location: Location, type: EntityType?, size: HitboxSize? = null): Boolean {
        val block = location.block
        val settings = context.settings
        val hasRoom = !settings.checkSpawnSpace ||
            hasRoomFor(block, type) && (size == null || context.hitboxes.fits(location, size))
        val hasGround = !settings.requireSolidGround || block.getRelative(BlockFace.DOWN).type.isSolid

        return hasRoom && hasGround && (!settings.checkLightLevel || isDarkEnoughFor(block, type))
    }

    /**
     * How many of [mobId] are already around the spawner at [location].
     *
     * Roughly vanilla's check box: the spawn range doubled outwards, a few blocks tall.
     * A stacked mob counts as every mob it stands in for, as otherwise a stack of sixty
     * reads as one and the cap is never reached.
     */
    fun countNearby(location: Location, spawnRange: Int, mobId: String): Int {
        val world = location.world
        val matches = mobMatcher(mobId)
        val range = spawnRange.toDouble() * 2

        return when {
            world == null -> {
                Int.MAX_VALUE
            }

            matches == null -> {
                0
            }

            else -> {
                world.getNearbyEntities(location, range, NEARBY_CHECK_HEIGHT, range)
                    .filter(matches)
                    .sumOf { (it as? Mob)?.run { stack.size } ?: 1 }
            }
        }
    }

    /**
     * How many more of [mobId] the chunk at [location] can take before the spawners for
     * that mob in it stop.
     *
     * Only mobs of the spawner's own kind count, matched the same way as [countNearby]:
     * the same EcoMob, or for a vanilla spawner the same entity type. A zombie farm
     * filling a chunk doesn't hold up the skeleton spawner next to it, and a player's
     * pets and villagers never stop a spawner at all.
     *
     * This counts entities, not mobs. One stacked mob is one entity, however many mobs
     * it stands for: a stack of 60 counts as 1, the same as a single mob on its own. So
     * a limit of 50 is 50 things in the chunk, which with stacking on can be thousands
     * of mobs.
     *
     * The limit is about how much the server has to tick, and a stack is one thing to
     * tick, which is why it is counted the way it is.
     */
    fun entityBudget(location: Location, mobId: String): Int {
        val max = context.settings.maxMobsPerChunk
        val matches = if (max > 0) mobMatcher(mobId) else null

        return when {
            max <= 0 -> Int.MAX_VALUE
            matches == null -> max
            else -> (max - location.chunk.entities.count { it is Mob && matches(it) }).coerceAtLeast(0)
        }
    }

    private fun mobMatcher(mobId: String): ((Entity) -> Boolean)? {
        val ecoMobId = context.mobs.getMob(mobId)?.id
        val type = if (ecoMobId == null) entityTypeOrNull(mobId) else null
        val byEcoMob: (Entity) -> Boolean = { it is Mob && it.ecoMobId == ecoMobId }
        val byType: (Entity) -> Boolean = { it.type == type }

        return when {
            ecoMobId != null -> byEcoMob
            type != null -> byType
            else -> null
        }
    }

    private fun hasRoomFor(block: Block, type: EntityType?): Boolean =
        block.isPassable && (type in context.settings.shortMobs || block.getRelative(BlockFace.UP).isPassable)

    private fun isDarkEnoughFor(block: Block, type: EntityType?): Boolean {
        val settings = context.settings

        return when {
            type == null -> {
                true
            }

            type in settings.dimLightMobs -> {
                block.lightLevel <= settings.dimLightMax
            }

            block.world.environment !in settings.lightEnvironments || !needsDarkness(type) -> {
                true
            }

            else -> {
                block.lightFromBlocks <= settings.maxLightLevel && block.lightLevel <= settings.maxSkyLight
            }
        }
    }

    private fun needsDarkness(type: EntityType): Boolean {
        val entityClass = type.entityClass

        return entityClass != null && Monster::class.java.isAssignableFrom(entityClass)
    }
}
