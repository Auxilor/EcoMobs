package wiki.ecohub.ecomobs.goals.integration.target

import org.bukkit.entity.Player

class TargetGoalClosestPlayer(
    range: Double,
    interval: Int
) : TargetGoalPlayer(range, interval) {
    override fun select(players: List<Player>): Player? =
        players.minByOrNull { it.location.distanceSquared(mob.location) }
}
