package wiki.ecohub.ecomobs.goals.integration.target

import org.bukkit.entity.Player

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
}
