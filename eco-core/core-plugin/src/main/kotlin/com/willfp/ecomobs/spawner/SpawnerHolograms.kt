package com.willfp.ecomobs.spawner

import com.willfp.eco.core.integrations.hologram.Hologram
import com.willfp.eco.core.integrations.hologram.HologramManager
import com.willfp.eco.core.integrations.hologram.HologramOptions
import com.willfp.eco.util.formatEco
import com.willfp.eco.util.titlecase
import com.willfp.ecomobs.folia.atRegion
import org.bukkit.Chunk
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.entity.Player
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.floor

/**
 * The holograms above stacked spawners.
 *
 * Spawners sitting directly on top of each other share a single hologram at the top of
 * the column, summarising every mob in it. A column with a block on top and nothing
 * under it has the hologram below instead; it is still keyed by the column's top.
 *
 * A hologram is a single text display, anchored at the bottom centre of its text, with
 * extra lines stacking upwards; each line is about [LINE_HEIGHT] blocks tall. Above, the
 * text's base floats height - 1 over the top spawner's upper face. Below mirrors that:
 * the text's top sits height - 1 under the bottom spawner's base, so the anchor drops by
 * the text's own height too.
 *
 * Hanging below needs room: every block the text reaches into must be air, and the text
 * must not run into the hologram of another column further down, which would otherwise
 * claim the same space. A column looks [REACH] blocks down for one, and a block change
 * rebuilds the nearest column up to [REACH] blocks above it through open air. Past the
 * build limits there is no block to read: open sky above the top of the world, and the
 * void below the bottom of it.
 */
object SpawnerHolograms {
    private const val BLOCK_CENTRE = 0.5

    private const val LINE_HEIGHT = 0.25

    private const val REACH = 8

    private val holograms = ConcurrentHashMap<Location, Hologram>()

    // The column each player is currently being shown, for look-at-only mode.
    private val lookingAt = ConcurrentHashMap<UUID, Location>()

    /**
     * Rebuilds every hologram in the column running through [location].
     *
     * Called after anything that changes a column's shape or contents, including the
     * removal of the spawner at [location] itself. The nearest column above is rebuilt
     * too, since whether its hologram can hang below depends on this one.
     */
    fun refresh(location: Location) {
        val world = location.world ?: return
        val x = location.blockX
        val z = location.blockZ

        var bottom = location.blockY
        var top = location.blockY

        while (isTracked(world, x, bottom - 1, z)) {
            bottom--
        }

        while (isTracked(world, x, top + 1, z)) {
            top++
        }

        // The span is cleared wholesale, because a removal can split one column in two.
        for (y in bottom..top) {
            remove(blockLocation(world, x, y, z))
        }

        var y = bottom

        while (y <= top) {
            if (!isTracked(world, x, y, z)) {
                y++
                continue
            }

            var columnTop = y

            while (isTracked(world, x, columnTop + 1, z)) {
                columnTop++
            }

            render(blockLocation(world, x, columnTop, z))

            y = columnTop + 1
        }

        if (hologramsCanMove()) {
            columnBottomAbove(world, x, top, z)?.let {
                refresh(blockLocation(world, x, it, z))
            }
        }
    }

    /**
     * Rebuilds every hologram, for when the config has changed under them.
     */
    fun reloadAll() {
        clear()

        for (spawner in PlacedSpawners.values()) {
            val location = spawner.location

            if (!location.isWorldLoaded || !location.isInLoadedChunk) {
                continue
            }

            // Called on reload, from the global region. Rebuilding a column reads the
            // spawner block states in it, so it runs on the region owning them.
            atRegion(location) {
                refresh(location)
            }
        }
    }

    fun clear() {
        for (hologram in holograms.values) {
            hologram.remove()
        }

        holograms.clear()
        lookingAt.clear()
    }

    /**
     * Drops the holograms in [chunk], which unload with it.
     */
    fun removeChunk(chunk: Chunk) {
        for (location in holograms.keys.toList()) {
            if (!location.isWorldLoaded || location.world != chunk.world) {
                continue
            }

            if (location.blockX shr 4 != chunk.x || location.blockZ shr 4 != chunk.z) {
                continue
            }

            remove(location)
        }
    }

    fun removeWorld(world: World) {
        for (location in holograms.keys.toList()) {
            if (location.isWorldLoaded && location.world == world) {
                remove(location)
            }
        }
    }

    /**
     * Shows the hologram of the column the player is looking at, and hides the one they
     * looked away from. Only used when the hologram is in look-at-only mode.
     */
    fun updateLookAt(player: Player) {
        val target = player.getTargetBlockExact(SpawnerStackSettings.lookAtDistance)
            ?.location
            ?.let { topOf(it) }

        val previous = lookingAt[player.uniqueId]

        if (previous == target) {
            return
        }

        if (previous != null) {
            holograms[previous]?.hide(player)
        }

        if (target == null) {
            lookingAt.remove(player.uniqueId)
            return
        }

        holograms[target]?.show(player)
        lookingAt[player.uniqueId] = target
    }

    private fun render(top: Location) {
        if (!SpawnerStackSettings.enabled || !SpawnerStackSettings.hologramEnabled) {
            return
        }

        // The hologram is a real entity, so it can only exist while the chunk it sits
        // in is loaded. The lines themselves come from the index, not the block states.
        if (!top.isWorldLoaded || !top.isInLoadedChunk) {
            return
        }

        val lines = linesFor(top) ?: return

        val hologram = HologramManager.createHologram(
            hologramAnchor(top, lines.size),
            HologramOptions.builder()
                .contents(lines)
                .visibleByDefault(!SpawnerStackSettings.lookAtOnly)
                .build()
        )

        holograms[top] = hologram
    }

    /**
     * Rebuilds the columns whose hologram could move now the block at [location] has
     * changed: the one directly below it, which it may cover, and the nearest one above
     * it through open air, whose hanging room it may block or free.
     */
    fun refreshAround(location: Location) {
        val world = location.world ?: return
        val x = location.blockX
        val y = location.blockY
        val z = location.blockZ

        if (isTracked(world, x, y - 1, z)) {
            refresh(blockLocation(world, x, y - 1, z))
        }

        columnBottomAbove(world, x, y, z)?.let {
            refresh(blockLocation(world, x, it, z))
        }
    }

    /**
     * Whether a change to the block at [location] could move a hologram: true when it
     * sits directly on top of a tracked column, or under one with only air between.
     */
    fun isAgainstColumn(location: Location): Boolean {
        val world = location.world
        val x = location.blockX
        val y = location.blockY
        val z = location.blockZ

        return hologramsCanMove() &&
            world != null &&
            (isTracked(world, x, y - 1, z) || columnBottomAbove(world, x, y, z) != null)
    }

    private fun hologramsCanMove() =
        SpawnerStackSettings.enabled &&
            SpawnerStackSettings.hologramEnabled &&
            SpawnerStackSettings.hologramMoveWhenCovered

    private fun columnBottomAbove(world: World, x: Int, y: Int, z: Int): Int? {
        val highest = (y + REACH).coerceAtMost(world.maxHeight - 1)

        return (y + 1..highest)
            .firstOrNull { !world.getBlockAt(x, it, z).type.isAir }
            ?.takeIf { isTracked(world, x, it, z) }
    }

    private fun hologramAnchor(top: Location, lineCount: Int): Location {
        val bottomY = columnBottomY(top)
        val base = bottomY + 1.0 - SpawnerStackSettings.hologramHeight - textHeight(lineCount)

        return if (hangsBelowColumn(top, bottomY, base)) {
            Location(top.world, top.blockX + BLOCK_CENTRE, base, top.blockZ + BLOCK_CENTRE)
        } else {
            top.clone().add(BLOCK_CENTRE, SpawnerStackSettings.hologramHeight, BLOCK_CENTRE)
        }
    }

    private fun textHeight(lineCount: Int) = lineCount * LINE_HEIGHT

    private fun columnBottomY(top: Location): Int {
        val world = top.world ?: return top.blockY
        val x = top.blockX
        val z = top.blockZ
        var bottom = top.blockY

        while (isTracked(world, x, bottom - 1, z)) {
            bottom--
        }

        return bottom
    }

    private fun hangsBelowColumn(top: Location, bottomY: Int, base: Double): Boolean {
        val world = top.world ?: return false
        val x = top.blockX
        val y = top.blockY
        val z = top.blockZ
        val lowestY = floor(base).toInt().coerceAtMost(bottomY - 1)

        return hologramsCanMove() &&
            isCoveredAbove(world, x, y, z) &&
            hasRoomBelow(world, x, z, bottomY, lowestY) &&
            !clashesWithColumnBelow(world, x, z, lowestY, base)
    }

    private fun isCoveredAbove(world: World, x: Int, y: Int, z: Int) =
        y + 1 < world.maxHeight && !world.getBlockAt(x, y + 1, z).type.isAir

    private fun hasRoomBelow(world: World, x: Int, z: Int, bottomY: Int, lowestY: Int) =
        lowestY >= world.minHeight &&
            (lowestY until bottomY).all { world.getBlockAt(x, it, z).type.isAir }

    private fun clashesWithColumnBelow(world: World, x: Int, z: Int, lowestY: Int, base: Double): Boolean {
        val lowerTop = firstSolidBelow(world, x, lowestY, z)
            ?.takeIf { isTracked(world, x, it, z) }
            ?: return false

        val lowerLines = linesFor(blockLocation(world, x, lowerTop, z))?.size ?: 0

        return lowerTop + SpawnerStackSettings.hologramHeight + textHeight(lowerLines) > base
    }

    private fun firstSolidBelow(world: World, x: Int, y: Int, z: Int): Int? {
        val lowest = (y - REACH).coerceAtLeast(world.minHeight)

        return (y - 1 downTo lowest).firstOrNull { !world.getBlockAt(x, it, z).type.isAir }
    }

    /**
     * One line per distinct mob in the column, with the stack sizes summed, largest
     * first. Shown for every spawner, including a lone one standing at a stack of one.
     * Null only when nothing in the column names a mob.
     */
    private fun linesFor(top: Location): List<String>? {
        val world = top.world ?: return null
        val x = top.blockX
        val z = top.blockZ

        val sizes = mutableMapOf<String, Int>()

        var y = top.blockY

        while (isTracked(world, x, y, z)) {
            val spawner = PlacedSpawners[blockLocation(world, x, y, z)]
            val mob = spawner?.mobId

            if (mob != null) {
                sizes[mob] = (sizes[mob] ?: 0) + spawner.stackSize.coerceAtLeast(1)
            }

            y--
        }

        if (sizes.isEmpty()) {
            return null
        }

        val lines = sizes.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { (mob, size) ->
                SpawnerStackSettings.hologramLine
                    .replace("%size%", size.toString())
                    .replace("%max_stack_size%", SpawnerStackSettings.maxSizeFor(mob).toString())
                    .replace("%mob%", mob)
                    .replace("%mob_formatted%", mob.replace("_", " ").titlecase())
                    .formatEco()
            }

        val header = SpawnerStackSettings.hologramHeader

        return if (header.isEmpty()) lines else listOf(header.formatEco()) + lines
    }

    /**
     * The top of the column containing [location], or null if nothing is tracked there.
     */
    private fun topOf(location: Location): Location? {
        val world = location.world ?: return null
        val x = location.blockX
        val z = location.blockZ

        if (!isTracked(world, x, location.blockY, z)) {
            return null
        }

        var top = location.blockY

        while (isTracked(world, x, top + 1, z)) {
            top++
        }

        return blockLocation(world, x, top, z)
    }

    private fun remove(location: Location) {
        holograms.remove(location)?.remove()
        lookingAt.values.removeIf { it == location }
    }

    private fun isTracked(world: World, x: Int, y: Int, z: Int) =
        PlacedSpawners.contains(blockLocation(world, x, y, z))

    private fun blockLocation(world: World, x: Int, y: Int, z: Int) =
        Location(world, x.toDouble(), y.toDouble(), z.toDouble())
}
