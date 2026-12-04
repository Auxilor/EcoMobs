package com.willfp.ecomobs.api.spawner

/** What a spawner block or spawner item is set to, with unset values filled in from the defaults. */
data class SpawnerSettings(
    val mob: String?,
    val delayMin: Int,
    val delayMax: Int,
    val spawnCount: Int,
    val spawnRange: Int,
    val playerRange: Int,
    val maxNearby: Int,
    val pickup: String,
    val particle: String?,
    val explosionProof: Boolean,
    val noAI: Boolean,
    val stackSize: Int
)
