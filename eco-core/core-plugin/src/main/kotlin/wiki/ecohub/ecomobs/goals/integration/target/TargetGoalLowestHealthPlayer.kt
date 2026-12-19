package wiki.ecohub.ecomobs.goals.integration.target

import org.bukkit.entity.Player
import wiki.ecohub.config.Config
import wiki.ecohub.config.serial.KeyedDeserializer
import wiki.ecohub.core.platform.namespacedKeyOf

class TargetGoalLowestHealthPlayer(
    range: Double,
    interval: Int
) : TargetGoalPlayer(range, interval) {
    override fun select(players: List<Player>): Player? = players.minByOrNull { it.health }

    object Deserializer : KeyedDeserializer<TargetGoalLowestHealthPlayer> {
        override fun getKey() = namespacedKeyOf(namespace = "ecomobs", key = "lowest_health_player")

        override fun deserialize(config: Config): TargetGoalLowestHealthPlayer {
            return TargetGoalLowestHealthPlayer(
                (config.getDoubleOrNull("range") ?: DEFAULT_TARGET_RANGE).coerceAtLeast(1.0),
                (config.getIntOrNull("interval") ?: DEFAULT_TARGET_INTERVAL).coerceAtLeast(1)
            )
        }
    }
}
