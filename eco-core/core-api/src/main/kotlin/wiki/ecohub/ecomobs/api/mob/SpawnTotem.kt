package wiki.ecohub.ecomobs.api.mob

import org.bukkit.Material

/** The three blocks, stacked top to bottom, that spawn a mob when built. */
data class SpawnTotem(
    /**
     * The top block.
     */
    val top: Material,
    /**
     * The middle block.
     */
    val middle: Material,
    /**
     * The bottom block.
     */
    val bottom: Material
)
