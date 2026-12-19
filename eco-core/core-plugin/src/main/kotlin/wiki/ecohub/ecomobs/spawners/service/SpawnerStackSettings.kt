package wiki.ecohub.ecomobs.spawners.service

import wiki.ecohub.config.Config

/**
 * The spawner stacking settings, cached so the display loop doesn't re-read the config.
 */
class SpawnerStackSettings {
    @Volatile
    var enabled = false
        private set

    @Volatile
    var maxSize = 64
        private set

    @Volatile
    var hologramEnabled = true
        private set

    @Volatile
    var lookAtOnly = false
        private set

    @Volatile
    var lookAtDistance = 5
        private set

    @Volatile
    var hologramHeight = 1.5
        private set

    @Volatile
    var hologramLine = ""
        private set

    @Volatile
    var hologramHeader = ""
        private set

    fun reload(config: Config) {

        enabled = config.getBool("spawner-stacking.enabled")
        maxSize = config.getInt("spawner-stacking.max-size").coerceAtLeast(2)

        hologramEnabled = config.getBool("spawner-stacking.hologram.enabled")
        lookAtOnly = config.getBool("spawner-stacking.hologram.look-at-only")
        lookAtDistance = config.getInt("spawner-stacking.hologram.look-at-distance").coerceAtLeast(1)
        hologramHeight = config.getDouble("spawner-stacking.hologram.height")
        hologramLine = config.getString("spawner-stacking.hologram.line")
        hologramHeader = config.getString("spawner-stacking.hologram.header")
    }
}
