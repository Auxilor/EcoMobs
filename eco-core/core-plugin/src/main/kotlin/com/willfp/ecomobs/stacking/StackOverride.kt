package com.willfp.ecomobs.stacking

import com.willfp.eco.core.config.interfaces.Config
import com.willfp.ecomobs.plugin
import com.willfp.ecomobs.spawner.SpawnerAttributes

/**
 * One mob's own stacking settings. Null means the mob uses the global value.
 */
data class StackOverride(
    val enabled: Boolean?,
    val maxSize: Int?
)

/**
 * The stacking overrides listed at [path], by lowercase mob ID.
 */
internal fun Config.stackOverrides(path: String): Map<String, StackOverride> =
    getSubsections(path).mapNotNull { config ->
        val mobId = config.getString("mob")

        if (SpawnerAttributes.isValidMob(mobId)) {
            mobId.lowercase() to StackOverride(
                config.getBoolOrNull("enabled"),
                config.getIntOrNull("max-size")?.coerceAtLeast(2)
            )
        } else {
            plugin.logger.warning("Unknown mob '$mobId' in $path, skipping it.")
            null
        }
    }.toMap()
