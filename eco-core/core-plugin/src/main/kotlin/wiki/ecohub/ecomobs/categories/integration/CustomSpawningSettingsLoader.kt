package wiki.ecohub.ecomobs.categories.integration

import wiki.ecohub.ecomobs.categories.model.CustomSpawningSettings
import wiki.ecohub.config.Config

/** Reads the `custom-spawning` section of config.yml. */
object CustomSpawningSettingsLoader {
    fun load(config: Config): CustomSpawningSettings = CustomSpawningSettings(
        spawnRate = config.getInt("custom-spawning.spawn-rate").toLong(),
        radius = config.getInt("custom-spawning.radius-around-player"),
        maxPoints = config.getInt("custom-spawning.max-points-per-player"),
        maxAttempts = config.getInt("custom-spawning.max-attempts"),
        maxMobs = config.getInt("custom-spawning.max-mobs-per-player")
    )
}
