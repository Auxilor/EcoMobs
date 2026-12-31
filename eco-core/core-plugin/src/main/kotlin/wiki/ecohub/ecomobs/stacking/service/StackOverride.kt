package wiki.ecohub.ecomobs.stacking.service

import java.util.logging.Logger
import wiki.ecohub.config.Config

/**
 * One mob's own stacking settings. Null means the mob uses the global value.
 */
data class StackOverride(
    val enabled: Boolean?,
    val maxSize: Int?
)

/**
 * The stacking overrides listed at [path], by lowercase mob ID. Entries whose mob
 * fails [isValidMob] are logged to [logger] and skipped.
 */
internal fun Config.stackOverrides(
    path: String,
    logger: Logger,
    isValidMob: (String) -> Boolean
): Map<String, StackOverride> =
    getSubsections(path).mapNotNull { config ->
        val mobId = config.getString("mob")

        if (isValidMob(mobId)) {
            mobId.lowercase() to StackOverride(
                enabled = config.getBoolOrNull("enabled"),
                maxSize = config.getIntOrNull("max-size")?.coerceAtLeast(2)
            )
        } else {
            logger.warning("Unknown mob '$mobId' in $path, skipping it.")
            null
        }
    }.toMap()
