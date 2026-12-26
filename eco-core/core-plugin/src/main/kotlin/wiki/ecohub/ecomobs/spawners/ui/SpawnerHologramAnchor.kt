package wiki.ecohub.ecomobs.spawners.ui

import wiki.ecohub.ecomobs.spawners.service.SpawnerColumns
import wiki.ecohub.ecomobs.spawners.service.SpawnerStackSettings
import wiki.ecohub.ecomobs.spawners.service.blockLocation
import org.bukkit.Location
import kotlin.math.floor

private const val BLOCK_CENTRE = 0.5

private const val LINE_HEIGHT = 0.25

/**
 * Where the hologram of a column goes: above it, or below it when a block covers its top.
 *
 * A hologram is anchored at the bottom centre of its text, and each line is about [LINE_HEIGHT]
 * blocks tall. Above, the text floats height - 1 over the top spawner's upper face. Below mirrors
 * that, so the anchor drops by the height of the text too.
 *
 * Hanging below needs room: every block the text reaches into must be air, and the text must not run
 * into the hologram of another column further down.
 */
class SpawnerHologramAnchor(
    private val settings: SpawnerStackSettings,
    private val columns: SpawnerColumns,
    private val text: SpawnerHologramText
) {
    /** The anchor of a hologram with [lineCount] lines, for the column with its highest spawner at [top]. */
    fun locate(top: Location, lineCount: Int): Location {
        val bottomY = columns.bottomOf(top)
        val base = bottomY + 1.0 - settings.hologramHeight - lineCount * LINE_HEIGHT
        val above = top.clone().add(BLOCK_CENTRE, settings.hologramHeight, BLOCK_CENTRE)

        return if (settings.hologramMovesWhenCovered && isCovered(top) && fitsBelow(top, bottomY, base)) {
            above.also { it.y = base }
        } else {
            above
        }
    }

    private fun isCovered(top: Location): Boolean {
        val world = top.world ?: return false

        return top.blockY + 1 < world.maxHeight &&
            !world.getBlockAt(top.blockX, top.blockY + 1, top.blockZ).type.isAir
    }

    private fun fitsBelow(top: Location, bottomY: Int, base: Double): Boolean {
        val world = top.world ?: return false
        val lowestY = floor(base).toInt().coerceAtMost(bottomY - 1)

        return lowestY >= world.minHeight &&
            (lowestY until bottomY).all { world.getBlockAt(top.blockX, it, top.blockZ).type.isAir } &&
            highestTextBelow(blockLocation(world = world, x = top.blockX, y = lowestY, z = top.blockZ)) <= base
    }

    private fun highestTextBelow(lowest: Location): Double {
        val lowerTop = columns.nearestBelow(lowest) ?: return Double.NEGATIVE_INFINITY
        val lineCount = text.linesFor(lowerTop)?.size ?: 0

        return lowerTop.y + settings.hologramHeight + lineCount * LINE_HEIGHT
    }
}
