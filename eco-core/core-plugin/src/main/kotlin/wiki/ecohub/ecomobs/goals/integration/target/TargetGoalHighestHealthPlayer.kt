package wiki.ecohub.ecomobs.goals.integration.target

import org.bukkit.entity.Player
import wiki.ecohub.config.Config
import wiki.ecohub.config.serial.KeyedDeserializer
import wiki.ecohub.core.platform.namespacedKeyOf

class TargetGoalHighestHealthPlayer(
    range: Double,
    interval: Int
) : TargetGoalPlayer(range, interval) {
    override fun select(players: List<Player>): Player? = players.maxByOrNull { it.health }

    object Deserializer : KeyedDeserializer<TargetGoalHighestHealthPlayer> {
        override fun getKey() = namespacedKeyOf(namespace = "ecomobs", key = "highest_health_player")

        override fun deserialize(config: Config): TargetGoalHighestHealthPlayer {
            return TargetGoalHighestHealthPlayer(
                (config.getDoubleOrNull("range") ?: DEFAULT_TARGET_RANGE).coerceAtLeast(1.0),
                (config.getIntOrNull("interval") ?: DEFAULT_TARGET_INTERVAL).coerceAtLeast(1)
            )
        }
    }
}
