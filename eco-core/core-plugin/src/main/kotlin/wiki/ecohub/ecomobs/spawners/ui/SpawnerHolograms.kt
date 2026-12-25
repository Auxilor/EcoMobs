package wiki.ecohub.ecomobs.spawners.ui

import wiki.ecohub.ecomobs.spawners.service.PlacedSpawners
import wiki.ecohub.ecomobs.spawners.service.SpawnerColumns
import wiki.ecohub.ecomobs.spawners.service.SpawnerContext
import wiki.ecohub.ecomobs.spawners.service.blockLocation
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

/**
 * The holograms above stacked spawners.
 *
 * Spawners sitting directly on top of each other share a single hologram at the top of
 * the column, summarising every mob in it. [SpawnerHologramAnchor] decides where it goes;
 * it is always keyed by the column's top.
 *
 * In `render`: The hologram is a real entity, so it can only exist while the chunk it sits
 * in is loaded. The lines themselves come from the index, not the block states.
 */
class SpawnerHolograms(
    private val context: SpawnerContext,
    private val placed: PlacedSpawners
) {
    private val columns = SpawnerColumns(placed)

    private val text = SpawnerHologramText(context.stackSettings, placed)

    private val anchor = SpawnerHologramAnchor(context.stackSettings, columns, text)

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
     * The nearest column above is rebuilt too, as whether its hologram fits below it
     * depends on this one.
     */
    fun refresh(location: Location) {
        val world = location.world ?: return
        val x = location.blockX
        val z = location.blockZ

        var bottom = location.blockY
        var top = location.blockY

        while (columns.isTracked(world, x, bottom - 1, z)) {
            bottom--
        }

        while (columns.isTracked(world, x, top + 1, z)) {
            top++
        }

        for (y in bottom..top) {
            remove(blockLocation(world, x, y, z))
        }

        var y = bottom

        while (y <= top) {
            if (!columns.isTracked(world, x, y, z)) {
                y++
                continue
            }

            var columnTop = y

            while (columns.isTracked(world, x, columnTop + 1, z)) {
                columnTop++
            }

            render(blockLocation(world, x, columnTop, z))

            y = columnTop + 1
        }

        if (context.stackSettings.hologramMovesWhenCovered) {
            columns.nearestAbove(blockLocation(world, x, top, z))?.let { refresh(it) }
        }
    }

    /**
     * Rebuilds the columns whose hologram could move now that the block at [location] is
     * about to change. The change itself happens after the event, so this waits a tick.
     */
    fun refreshAround(location: Location) {
        val settings = context.stackSettings
        val canMove = settings.enabled && settings.hologramEnabled && settings.hologramMovesWhenCovered

        if (canMove && columns.around(location).isNotEmpty()) {
            context.plugin.scheduler.atLocation(location).run {
                columns.around(location).forEach { refresh(it) }
            }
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
            ?.run { columns.topOf(location) }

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
        val lines = if (isEnabled && isLoaded) text.linesFor(top) else null

        if (lines != null) {
            holograms.show(
                key = top,
                location = anchor.locate(top, lines.size),
                options = HologramOptions.builder()
                    .contents(lines)
                    .visibleByDefault(!context.stackSettings.lookAtOnly)
                    .build()
            )
        }
    }

    private fun remove(location: Location) {
        holograms.remove(location)
        lookingAt.values.removeIf { it == location }
    }
}
