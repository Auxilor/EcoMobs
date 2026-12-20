package wiki.ecohub.ecomobs.spawners.ui

import wiki.ecohub.ecomobs.spawners.service.PlacedSpawners
import wiki.ecohub.ecomobs.spawners.service.SpawnerContext
import wiki.ecohub.ecomobs.spawners.service.spawner
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import org.bukkit.Chunk
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.entity.Player
import wiki.ecohub.game.world.isInLoadedChunk
import wiki.ecohub.game.world.runOwned
import wiki.ecohub.provider.hologram.HologramOptions
import wiki.ecohub.provider.hologram.HologramSet
import wiki.ecohub.ui.text.StringUtils
import wiki.ecohub.ui.text.formatEco

private const val BLOCK_CENTRE = 0.5

/**
 * The holograms above stacked spawners.
 *
 * Spawners sitting directly on top of each other share a single hologram at the top of
 * the column, summarising every mob in it.
 *
 * In `render`: The hologram is a real entity, so it can only exist while the chunk it sits
 * in is loaded. The lines themselves come from the index, not the block states.
 *
 * `linesFor`: One line per distinct mob in the column, with the stack sizes summed, largest
 * first. Shown for every spawner, including a lone one standing at a stack of one.
 * Null only when nothing in the column names a mob.
 *
 * `topOf`: The top of the column containing [location], or null if nothing is tracked there.
 */
class SpawnerHolograms(
    private val context: SpawnerContext,
    private val placed: PlacedSpawners
) {
    private val holograms = HologramSet<Location>()

    // The column each player is currently being shown, for look-at-only mode.
    private val lookingAt = ConcurrentHashMap<UUID, Location>()

    /**
     * Rebuilds every hologram in the column running through [location].
     *
     * Called after anything that changes a column's shape or contents, including the
     * removal of the spawner at [location] itself.
     *
     * The span is cleared wholesale, because a removal can split one column in two.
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
     *
     * Called on reload, from the global region. Rebuilding a column reads the
     * spawner block states in it, so it runs on the region owning them.
     */
    fun reloadAll() {
        clear()

        for (spawner in placed.values) {
            val location = spawner.location

            if (!location.isWorldLoaded || !location.isInLoadedChunk) {
                continue
            }

            location.runOwned(context.plugin) {
                refresh(location)
            }
        }
    }

    fun clear() {
        holograms.clear()
        lookingAt.clear()
    }

    /**
     * Drops the holograms in [chunk], which unload with it.
     */
    fun removeChunk(chunk: Chunk) {
        for (location in holograms.keys()) {
            val inChunk = location.isWorldLoaded && location.world == chunk.world &&
                location.blockX shr 4 == chunk.x && location.blockZ shr 4 == chunk.z

            if (inChunk) {
                remove(location)
            }
        }
    }

    fun removeWorld(world: World) {
        for (location in holograms.keys()) {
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
        val target = player.getTargetBlockExact(context.stackSettings.lookAtDistance)
            ?.run { topOf(location) }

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
        val isEnabled = context.stackSettings.enabled && context.stackSettings.hologramEnabled
        val isLoaded = top.isWorldLoaded && top.isInLoadedChunk
        val lines = if (isEnabled && isLoaded) linesFor(top) else null

        if (lines != null) {
            holograms.show(
                key = top,
                location = top.clone().add(BLOCK_CENTRE, context.stackSettings.hologramHeight, BLOCK_CENTRE),
                options = HologramOptions.builder()
                    .contents(lines)
                    .visibleByDefault(!context.stackSettings.lookAtOnly)
                    .build()
            )
        }
    }

    private fun linesFor(top: Location): List<String>? {
        val world = top.world ?: return null
        val x = top.blockX
        val z = top.blockZ

        val sizes = mutableMapOf<String, Int>()

        var y = top.blockY

        while (isTracked(world, x, y, z)) {
            val spawner = placed[blockLocation(world, x, y, z)]
            val mob = spawner?.mobId

            if (mob != null) {
                sizes[mob] = (sizes[mob] ?: 0) + spawner.stackSize.coerceAtLeast(1)
            }

            y--
        }

        val lines = sizes.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { (mob, size) ->
                context.stackSettings.hologramLine
                    .replace(oldValue = "%size%", newValue = size.toString())
                    .replace(oldValue = "%max_stack_size%", newValue = context.stackSettings.maxSizeFor(mob).toString())
                    .replace(oldValue = "%mob%", newValue = mob)
                    .replace(
                        oldValue = "%mob_formatted%",
                        newValue = StringUtils.toTitleCase(mob.replace(oldValue = "_", newValue = " "))
                    )
                    .formatEco()
            }

        val header = context.stackSettings.hologramHeader

        return when {
            sizes.isEmpty() -> null
            header.isEmpty() -> lines
            else -> listOf(header.formatEco()) + lines
        }
    }

    private fun topOf(location: Location): Location? {
        val world = location.world
        val x = location.blockX
        val z = location.blockZ

        if (world == null || !isTracked(world, x, location.blockY, z)) {
            return null
        }

        var top = location.blockY

        while (isTracked(world, x, top + 1, z)) {
            top++
        }

        return blockLocation(world, x, top, z)
    }

    private fun remove(location: Location) {
        holograms.remove(location)
        lookingAt.values.removeIf { it == location }
    }

    private fun isTracked(world: World, x: Int, y: Int, z: Int) =
        placed[blockLocation(world, x, y, z)] != null
}

private fun blockLocation(world: World, x: Int, y: Int, z: Int) =
    Location(world, x.toDouble(), y.toDouble(), z.toDouble())
