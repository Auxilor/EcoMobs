package wiki.ecohub.ecomobs.goals.integration.target

import wiki.ecohub.ecomobs.mobs.service.TopDamagerService
import org.bukkit.entity.Player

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
}
