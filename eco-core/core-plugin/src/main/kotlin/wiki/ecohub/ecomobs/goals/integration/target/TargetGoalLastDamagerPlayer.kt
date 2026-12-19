package wiki.ecohub.ecomobs.goals.integration.target

import wiki.ecohub.ecomobs.mobs.service.TopDamagerService
import org.bukkit.entity.Player
import wiki.ecohub.config.Config
import wiki.ecohub.config.serial.KeyedDeserializer
import wiki.ecohub.core.platform.namespacedKeyOf

class TargetGoalLastDamagerPlayer(
    range: Double,
    interval: Int,
    private val topDamagers: TopDamagerService
) : TargetGoalPlayer(range, interval) {
    override fun select(players: List<Player>): Player? {
        return topDamagers.getLastDamager(mob)?.let { uuid ->
            players.firstOrNull { it.uniqueId == uuid }
        }
    }

    class Deserializer(
        private val topDamagers: TopDamagerService
    ) : KeyedDeserializer<TargetGoalLastDamagerPlayer> {
        override fun getKey() = namespacedKeyOf(namespace = "ecomobs", key = "last_damager_player")

        override fun deserialize(config: Config): TargetGoalLastDamagerPlayer {
            return TargetGoalLastDamagerPlayer(
                (config.getDoubleOrNull("range") ?: DEFAULT_TARGET_RANGE).coerceAtLeast(1.0),
                (config.getIntOrNull("interval") ?: DEFAULT_TARGET_INTERVAL).coerceAtLeast(1),
                topDamagers
            )
        }
    }
}
