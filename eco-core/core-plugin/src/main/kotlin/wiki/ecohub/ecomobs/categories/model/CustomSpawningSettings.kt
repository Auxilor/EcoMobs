package wiki.ecohub.ecomobs.categories.model

/** The `custom-spawning` section of config.yml. */
data class CustomSpawningSettings(
    val spawnRate: Long,
    val radius: Int,
    val maxPoints: Int,
    val maxAttempts: Int,
    val maxMobs: Int
)
