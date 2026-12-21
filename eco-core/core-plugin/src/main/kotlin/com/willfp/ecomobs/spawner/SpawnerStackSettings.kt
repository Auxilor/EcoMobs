package com.willfp.ecomobs.spawner

import com.willfp.ecomobs.plugin
import com.willfp.ecomobs.stacking.StackOverride
import com.willfp.ecomobs.stacking.stackOverrides

/**
 * The spawner stacking settings, cached so the display loop doesn't re-read the config.
 */
object SpawnerStackSettings {
    var enabled = false
        private set

    var maxSize = 64
        private set

    private var overrides = emptyMap<String, StackOverride>()

    var hologramEnabled = true
        private set

    var lookAtOnly = false
        private set

    var lookAtDistance = 5
        private set

    var hologramHeight = 1.5
        private set

    @Volatile
    var hologramMoveWhenCovered = true
        private set

    var hologramLine = ""
        private set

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

    fun reload() {
        val config = plugin.configYml

        enabled = config.getBool("spawner-stacking.enabled")
        maxSize = config.getInt("spawner-stacking.max-size").coerceAtLeast(2)
        overrides = config.stackOverrides("spawner-stacking.mob-overrides")

        hologramEnabled = config.getBool("spawner-stacking.hologram.enabled")
        lookAtOnly = config.getBool("spawner-stacking.hologram.look-at-only")
        lookAtDistance = config.getInt("spawner-stacking.hologram.look-at-distance").coerceAtLeast(1)
        hologramHeight = config.getDouble("spawner-stacking.hologram.height")
        hologramMoveWhenCovered = config.getBool("spawner-stacking.hologram.move-when-covered")
        hologramLine = config.getString("spawner-stacking.hologram.line")
        hologramHeader = config.getString("spawner-stacking.hologram.header")
    }
}
