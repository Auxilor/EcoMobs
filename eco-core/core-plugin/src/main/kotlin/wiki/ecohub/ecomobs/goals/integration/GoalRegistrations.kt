package wiki.ecohub.ecomobs.goals.integration

import wiki.ecohub.ecomobs.goals.integration.entity.RandomTeleportDeserializer
import wiki.ecohub.ecomobs.goals.integration.target.TargetGoalClosestPlayer
import wiki.ecohub.ecomobs.goals.integration.target.TargetGoalDeserializer
import wiki.ecohub.ecomobs.goals.integration.target.TargetGoalHighestArmorPlayer
import wiki.ecohub.ecomobs.goals.integration.target.TargetGoalHighestHealthPlayer
import wiki.ecohub.ecomobs.goals.integration.target.TargetGoalLastDamagerPlayer
import wiki.ecohub.ecomobs.goals.integration.target.TargetGoalLowestArmorPlayer
import wiki.ecohub.ecomobs.goals.integration.target.TargetGoalLowestHealthPlayer
import wiki.ecohub.ecomobs.goals.integration.target.TargetGoalMostCrowdedPlayer
import wiki.ecohub.ecomobs.goals.integration.target.TargetGoalNotLookingPlayer
import wiki.ecohub.ecomobs.goals.integration.target.TargetGoalPlayer
import wiki.ecohub.ecomobs.goals.integration.target.TargetGoalRandomPlayer
import wiki.ecohub.ecomobs.goals.integration.target.TargetGoalTopDamagerPlayer
import wiki.ecohub.ecomobs.mobs.service.TopDamagerService
import java.util.logging.Logger
import wiki.ecohub.game.entity.ai.EntityGoals
import wiki.ecohub.game.entity.ai.TargetGoals

private const val DEFAULT_CROWD_RADIUS = 5.0

/** The custom AI goals EcoMobs adds, usable under `custom-ai` in any mob config. */
class GoalRegistrations(
    private val logger: Logger,
    private val topDamagers: TopDamagerService
) {
    fun registerAll() {
        EntityGoals.register(RandomTeleportDeserializer(logger))
        registerTargeting("closest_player", ::TargetGoalClosestPlayer)
        registerTargeting("highest_armor_player", ::TargetGoalHighestArmorPlayer)
        registerTargeting("highest_health_player", ::TargetGoalHighestHealthPlayer)
        registerTargeting("last_damager_player") { range, interval ->
            TargetGoalLastDamagerPlayer(range, interval, topDamagers)
        }
        registerTargeting("lowest_armor_player", ::TargetGoalLowestArmorPlayer)
        registerTargeting("lowest_health_player", ::TargetGoalLowestHealthPlayer)
        TargetGoals.register(
            TargetGoalDeserializer("most_crowded_player") { range, interval, config ->
                val radius = config.getDoubleOrNull("radius") ?: DEFAULT_CROWD_RADIUS
                TargetGoalMostCrowdedPlayer(range, interval, radius.coerceAtLeast(1.0))
            }
        )
        registerTargeting("not_looking_player", ::TargetGoalNotLookingPlayer)
        registerTargeting("random_player", ::TargetGoalRandomPlayer)
        registerTargeting("top_damager_player") { range, interval ->
            TargetGoalTopDamagerPlayer(range, interval, topDamagers)
        }
    }

    private fun registerTargeting(id: String, create: (range: Double, interval: Int) -> TargetGoalPlayer) {
        TargetGoals.register(TargetGoalDeserializer(id) { range, interval, _ -> create(range, interval) })
    }
}
