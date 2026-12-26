package wiki.ecohub.ecomobs.spawners.service

import java.util.logging.Logger
import wiki.ecohub.config.Config
import wiki.ecohub.ecomobs.stacking.service.StackOverride
import wiki.ecohub.ecomobs.stacking.service.stackOverrides

/**
 * The spawner stacking settings, cached so the display loop doesn't re-read the config.
 */
class SpawnerStackSettings(
    private val logger: Logger,
    private val isValidMob: (String) -> Boolean
) {
    @Volatile
    var enabled = false
        private set

    @Volatile
    var maxSize = 64
        private set

    @Volatile
    private var overrides = emptyMap<String, StackOverride>()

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
    var hologramMovesWhenCovered = true
        private set

    @Volatile
    var hologramLine = ""
        private set

    @Volatile
    var hologramHeader = ""
        private set

    /**
     * Whether spawners of [mobId] stack. Spawner stacking being off turns it off for
     * every mob, whatever the mob's own setting.
     */
    fun isEnabledFor(mobId: String?): Boolean =
        enabled && overrideFor(mobId)?.enabled != false

    /**
     * The most spawners a stack of [mobId] can hold: its own limit, or the global one.
     */
    fun maxSizeFor(mobId: String?): Int =
        overrideFor(mobId)?.maxSize ?: maxSize

    private fun overrideFor(mobId: String?): StackOverride? =
        mobId?.let { overrides[it.lowercase()] }

    fun reload(config: Config) {

        enabled = config.getBool("spawner-stacking.enabled")
        maxSize = config.getInt("spawner-stacking.max-size").coerceAtLeast(2)
        overrides = config.stackOverrides("spawner-stacking.mob-overrides", logger, isValidMob)

        hologramEnabled = config.getBool("spawner-stacking.hologram.enabled")
        lookAtOnly = config.getBool("spawner-stacking.hologram.look-at-only")
        lookAtDistance = config.getInt("spawner-stacking.hologram.look-at-distance").coerceAtLeast(1)
        hologramHeight = config.getDouble("spawner-stacking.hologram.height")
        hologramMovesWhenCovered = config.getBool("spawner-stacking.hologram.move-when-covered")
        hologramLine = config.getString("spawner-stacking.hologram.line")
        hologramHeader = config.getString("spawner-stacking.hologram.header")
    }
}
