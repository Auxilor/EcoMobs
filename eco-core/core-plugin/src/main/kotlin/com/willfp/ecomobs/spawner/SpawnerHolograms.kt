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

/**
 * The holograms above stacked spawners.
 *
 * Spawners sitting directly on top of each other share a single hologram at the top of
 * the column, summarising every mob in it. A column with a block on top and nothing
 * under it has the hologram below instead; it is still keyed by the column's top.
 *
 * Below mirrors the gap above. Height is measured from the base of the top block, so the
 * text floats height - 1 above its upper face; the same gap under the bottom block's base
 * puts it at bottom - (height - 1). Past the build limits there is no block to read: open
 * sky above the top of the world, and the void below the bottom of it.
 */
object SpawnerHolograms {
    private const val BLOCK_CENTRE = 0.5

    private val holograms = ConcurrentHashMap<Location, Hologram>()

    // The column each player is currently being shown, for look-at-only mode.
    private val lookingAt = ConcurrentHashMap<UUID, Location>()

    /**
     * Rebuilds every hologram in the column running through [location].
     *
     * Called after anything that changes a column's shape or contents, including the
     * removal of the spawner at [location] itself.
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
            hologramAnchor(top),
            HologramOptions.builder()
                .contents(lines)
                .visibleByDefault(!SpawnerStackSettings.lookAtOnly)
                .build()
        )

        holograms[top] = hologram
    }

    /**
     * Rebuilds the columns directly above and below [location], whose block has just
     * changed. A column's hologram moves depending on what sits against its two ends,
     * so a change there needs a rebuild even though no spawner was touched.
     */
    fun refreshAround(location: Location) {
        val world = location.world ?: return
        val x = location.blockX
        val y = location.blockY
        val z = location.blockZ

        if (isTracked(world, x, y - 1, z)) {
            refresh(blockLocation(world, x, y - 1, z))
        }

        if (isTracked(world, x, y + 1, z)) {
            refresh(blockLocation(world, x, y + 1, z))
        }
    }

    /**
     * Whether a change to the block at [location] could move a hologram: true when it
     * sits directly against the top or the bottom of a tracked column.
     */
    fun isAgainstColumn(location: Location): Boolean {
        val world = location.world
        val x = location.blockX
        val y = location.blockY
        val z = location.blockZ

        return hologramsCanMove() &&
            world != null &&
            (isTracked(world, x, y - 1, z) || isTracked(world, x, y + 1, z))
    }

    private fun hologramsCanMove() =
        SpawnerStackSettings.enabled &&
            SpawnerStackSettings.hologramEnabled &&
            SpawnerStackSettings.hologramMoveWhenCovered

    private fun hologramAnchor(top: Location): Location {
        val world = top.world
        val x = top.blockX
        val z = top.blockZ
        val bottomY = columnBottomY(top)

        return if (world != null && hangsBelowColumn(world, x, top.blockY, bottomY, z)) {
            Location(
                world,
                x + BLOCK_CENTRE,
                bottomY + 1.0 - SpawnerStackSettings.hologramHeight,
                z + BLOCK_CENTRE
            )
        } else {
            top.clone().add(BLOCK_CENTRE, SpawnerStackSettings.hologramHeight, BLOCK_CENTRE)
        }
    }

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

    private fun hangsBelowColumn(world: World, x: Int, topY: Int, bottomY: Int, z: Int) =
        hologramsCanMove() &&
            isCoveredAbove(world, x, topY, z) &&
            isOpenBelow(world, x, bottomY, z)

    private fun isCoveredAbove(world: World, x: Int, y: Int, z: Int) =
        y + 1 < world.maxHeight && !world.getBlockAt(x, y + 1, z).type.isAir

    private fun isOpenBelow(world: World, x: Int, y: Int, z: Int) =
        y - 1 >= world.minHeight && world.getBlockAt(x, y - 1, z).type.isAir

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
