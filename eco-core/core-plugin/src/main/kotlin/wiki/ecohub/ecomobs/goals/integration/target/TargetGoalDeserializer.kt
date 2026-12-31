package wiki.ecohub.ecomobs.goals.integration.target

import wiki.ecohub.config.Config
import wiki.ecohub.config.serial.KeyedDeserializer
import wiki.ecohub.core.platform.namespacedKeyOf

private const val DEFAULT_TARGET_RANGE = 40.0
private const val DEFAULT_TARGET_INTERVAL = 10

/** Reads the `range` and `interval` every player-targeting goal shares, and makes the goal with [create]. */
class TargetGoalDeserializer(
    private val id: String,
    private val create: (range: Double, interval: Int, config: Config) -> TargetGoalPlayer
) : KeyedDeserializer<TargetGoalPlayer> {
    override fun getKey() = namespacedKeyOf(namespace = "ecomobs", key = id)

    override fun deserialize(config: Config): TargetGoalPlayer = create(
        (config.getDoubleOrNull("range") ?: DEFAULT_TARGET_RANGE).coerceAtLeast(1.0),
        (config.getIntOrNull("interval") ?: DEFAULT_TARGET_INTERVAL).coerceAtLeast(1),
        config
    )
}
