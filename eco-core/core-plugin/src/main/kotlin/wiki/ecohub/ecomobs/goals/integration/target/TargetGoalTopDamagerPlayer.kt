package wiki.ecohub.ecomobs.goals.integration.target

import wiki.ecohub.ecomobs.mobs.service.TopDamagerService
import org.bukkit.entity.Player
import wiki.ecohub.config.Config
import wiki.ecohub.config.serial.KeyedDeserializer
import wiki.ecohub.core.platform.namespacedKeyOf

class TargetGoalTopDamagerPlayer(
    range: Double,
    interval: Int,
    private val topDamagers: TopDamagerService
) : TargetGoalPlayer(range, interval) {
    override fun select(players: List<Player>): Player? {
        return topDamagers.getDamagers(mob).firstNotNullOfOrNull { damager ->
            players.firstOrNull { it.uniqueId == damager.uuid }
        }
    }

    class Deserializer(
        private val topDamagers: TopDamagerService
    ) : KeyedDeserializer<TargetGoalTopDamagerPlayer> {
        override fun getKey() = namespacedKeyOf(namespace = "ecomobs", key = "top_damager_player")

        override fun deserialize(config: Config): TargetGoalTopDamagerPlayer {
            return TargetGoalTopDamagerPlayer(
                (config.getDoubleOrNull("range") ?: DEFAULT_TARGET_RANGE).coerceAtLeast(1.0),
                (config.getIntOrNull("interval") ?: DEFAULT_TARGET_INTERVAL).coerceAtLeast(1),
                topDamagers
            )
        }
    }
}
