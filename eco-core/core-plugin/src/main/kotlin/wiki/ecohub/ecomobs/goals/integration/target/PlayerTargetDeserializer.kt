package wiki.ecohub.ecomobs.goals.integration.target

import org.bukkit.NamespacedKey
import wiki.ecohub.config.ArgType
import wiki.ecohub.config.Config
import wiki.ecohub.config.arguments
import wiki.ecohub.game.entity.ai.TargetGoalDeserializer

private const val DEFAULT_TARGET_RANGE = 40.0
private const val DEFAULT_TARGET_INTERVAL = 10

/**
 * Reads the `range` and `interval` every player-targeting goal shares.
 *
 * A goal that overrides [arguments] has to repeat them.
 */
abstract class PlayerTargetDeserializer<T : TargetGoalPlayer>(key: NamespacedKey) : TargetGoalDeserializer<T>(key) {
    override val arguments = arguments {
        optional(
            name = "range",
            description = "The distance to scan for players.",
            type = ArgType.DOUBLE,
            default = "40",
            example = "40"
        )
        optional(
            name = "interval",
            description = "The time to wait between choosing a target, in ticks.",
            type = ArgType.INT,
            default = "10",
            example = "10"
        )
    }

    protected abstract fun create(range: Double, interval: Int, config: Config): T

    override fun create(config: Config): T = create(
        (config.getDoubleOrNull("range") ?: DEFAULT_TARGET_RANGE).coerceAtLeast(1.0),
        (config.getIntOrNull("interval") ?: DEFAULT_TARGET_INTERVAL).coerceAtLeast(1),
        config
    )
}
