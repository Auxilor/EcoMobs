package wiki.ecohub.ecomobs.spawners.ui

import wiki.ecohub.ecomobs.spawners.service.PlacedSpawners
import wiki.ecohub.ecomobs.spawners.service.SpawnerStackSettings
import wiki.ecohub.ecomobs.spawners.service.blockLocation
import org.bukkit.Location
import wiki.ecohub.ui.text.StringUtils
import wiki.ecohub.ui.text.formatEco

/** The text of the hologram shared by a column of spawners. */
class SpawnerHologramText(
    private val settings: SpawnerStackSettings,
    private val placed: PlacedSpawners
) {
    /**
     * One line per distinct mob in the column below [top], with the stack sizes summed, largest
     * first. Shown for every spawner, including a lone one standing at a stack of one.
     * Null only when nothing in the column names a mob.
     */
    fun linesFor(top: Location): List<String>? {
        val sizes = sizesFor(top)
        val header = settings.hologramHeader

        val lines = sizes.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { (mob, size) -> lineFor(mob, size) }

        return when {
            sizes.isEmpty() -> null
            header.isEmpty() -> lines
            else -> listOf(header.formatEco()) + lines
        }
    }

    private fun sizesFor(top: Location): Map<String, Int> {
        val world = top.world ?: return emptyMap()
        val sizes = mutableMapOf<String, Int>()

        var y = top.blockY
        var spawner = placed[blockLocation(world, top.blockX, y, top.blockZ)]

        while (spawner != null) {
            val mob = spawner.mobId

            if (mob != null) {
                sizes[mob] = (sizes[mob] ?: 0) + spawner.stackSize.coerceAtLeast(1)
            }

            y--
            spawner = placed[blockLocation(world, top.blockX, y, top.blockZ)]
        }

        return sizes
    }

    private fun lineFor(mob: String, size: Int): String =
        settings.hologramLine
            .replace(oldValue = "%size%", newValue = size.toString())
            .replace(oldValue = "%max_stack_size%", newValue = settings.maxSizeFor(mob).toString())
            .replace(oldValue = "%mob%", newValue = mob)
            .replace(
                oldValue = "%mob_formatted%",
                newValue = StringUtils.toTitleCase(mob.replace(oldValue = "_", newValue = " "))
            )
            .formatEco()
}
