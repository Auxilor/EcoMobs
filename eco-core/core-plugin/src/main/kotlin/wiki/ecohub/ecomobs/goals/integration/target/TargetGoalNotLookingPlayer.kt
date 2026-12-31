package wiki.ecohub.ecomobs.goals.integration.target

import org.bukkit.entity.Player

class TargetGoalNotLookingPlayer(
    range: Double,
    interval: Int
) : TargetGoalPlayer(range, interval) {
    override fun select(players: List<Player>): Player? {
        return players.filter { player ->
            player.eyeLocation.direction.dot(mob.eyeLocation.toVector().subtract(player.eyeLocation.toVector())) < 0
        }.minByOrNull { it.location.distanceSquared(mob.location) }
    }
}
