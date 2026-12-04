package com.willfp.ecomobs.api.mob

import org.bukkit.Material

/** The three blocks, stacked top to bottom, that spawn a mob when built. */
data class SpawnTotem(
    val top: Material,
    val middle: Material,
    val bottom: Material
)
