package wiki.ecohub.ecomobs.goals.integration.target

import org.bukkit.entity.Player
import wiki.ecohub.config.Config
import wiki.ecohub.config.serial.KeyedDeserializer
import wiki.ecohub.core.platform.namespacedKeyOf

private const val DEFAULT_CROWD_RADIUS = 5.0

class TargetGoalMostCrowdedPlayer(
    range: Double,
    interval: Int,
    private val radius: Double
) : TargetGoalPlayer(range, interval) {
    override fun select(players: List<Player>): Player? {
        val radiusSquared = radius * radius

        return players.maxWithOrNull(
            compareBy<Player> { player ->
                players.count { it !== player && it.location.distanceSquared(player.location) <= radiusSquared }
            }.thenByDescending { it.location.distanceSquared(mob.location) }
        )
    }

    object Deserializer : KeyedDeserializer<TargetGoalMostCrowdedPlayer> {
        override fun getKey() = namespacedKeyOf(namespace = "ecomobs", key = "most_crowded_player")

        override fun deserialize(config: Config): TargetGoalMostCrowdedPlayer {
            return TargetGoalMostCrowdedPlayer(
                (config.getDoubleOrNull("range") ?: DEFAULT_TARGET_RANGE).coerceAtLeast(1.0),
                (config.getIntOrNull("interval") ?: DEFAULT_TARGET_INTERVAL).coerceAtLeast(1),
                (config.getDoubleOrNull("radius") ?: DEFAULT_CROWD_RADIUS).coerceAtLeast(1.0)
            )
        }
    }
}
