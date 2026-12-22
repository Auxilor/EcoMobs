package wiki.ecohub.ecomobs.goals.integration.target

import org.bukkit.entity.Player

class TargetGoalHighestArmorPlayer(
    range: Double,
    interval: Int
) : TargetGoalPlayer(range, interval) {
    override fun select(players: List<Player>): Player? = players.maxByOrNull { it.armor }
}
