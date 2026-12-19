package wiki.ecohub.ecomobs.goals.integration.target

import org.bukkit.entity.Player
import wiki.ecohub.config.Config
import wiki.ecohub.config.serial.KeyedDeserializer
import wiki.ecohub.core.platform.namespacedKeyOf

class TargetGoalClosestPlayer(
    range: Double,
    interval: Int
) : TargetGoalPlayer(range, interval) {
    override fun select(players: List<Player>): Player? =
        players.minByOrNull { it.location.distanceSquared(mob.location) }

    object Deserializer : KeyedDeserializer<TargetGoalClosestPlayer> {
        override fun getKey() = namespacedKeyOf(namespace = "ecomobs", key = "closest_player")

        override fun deserialize(config: Config): TargetGoalClosestPlayer {
            return TargetGoalClosestPlayer(
                (config.getDoubleOrNull("range") ?: DEFAULT_TARGET_RANGE).coerceAtLeast(1.0),
                (config.getIntOrNull("interval") ?: DEFAULT_TARGET_INTERVAL).coerceAtLeast(1)
            )
        }
    }
}
