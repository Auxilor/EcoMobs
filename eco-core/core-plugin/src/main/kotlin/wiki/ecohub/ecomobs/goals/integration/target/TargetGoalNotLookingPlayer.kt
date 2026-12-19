package wiki.ecohub.ecomobs.goals.integration.target

import org.bukkit.entity.Player
import wiki.ecohub.config.Config
import wiki.ecohub.config.serial.KeyedDeserializer
import wiki.ecohub.core.platform.namespacedKeyOf

class TargetGoalNotLookingPlayer(
    range: Double,
    interval: Int
) : TargetGoalPlayer(range, interval) {
    override fun select(players: List<Player>): Player? {
        return players.filter { player ->
            player.eyeLocation.direction.dot(mob.eyeLocation.toVector().subtract(player.eyeLocation.toVector())) < 0
        }.minByOrNull { it.location.distanceSquared(mob.location) }
    }

    object Deserializer : KeyedDeserializer<TargetGoalNotLookingPlayer> {
        override fun getKey() = namespacedKeyOf(namespace = "ecomobs", key = "not_looking_player")

        override fun deserialize(config: Config): TargetGoalNotLookingPlayer {
            return TargetGoalNotLookingPlayer(
                (config.getDoubleOrNull("range") ?: DEFAULT_TARGET_RANGE).coerceAtLeast(1.0),
                (config.getIntOrNull("interval") ?: DEFAULT_TARGET_INTERVAL).coerceAtLeast(1)
            )
        }
    }
}
