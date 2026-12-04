package com.willfp.ecomobs.goals.integration

import com.willfp.ecomobs.goals.integration.entity.EntityGoalRandomTeleport
import com.willfp.ecomobs.goals.integration.target.TargetGoalClosestPlayer
import com.willfp.ecomobs.goals.integration.target.TargetGoalHighestArmorPlayer
import com.willfp.ecomobs.goals.integration.target.TargetGoalHighestHealthPlayer
import com.willfp.ecomobs.goals.integration.target.TargetGoalLastDamagerPlayer
import com.willfp.ecomobs.goals.integration.target.TargetGoalLowestArmorPlayer
import com.willfp.ecomobs.goals.integration.target.TargetGoalLowestHealthPlayer
import com.willfp.ecomobs.goals.integration.target.TargetGoalMostCrowdedPlayer
import com.willfp.ecomobs.goals.integration.target.TargetGoalNotLookingPlayer
import com.willfp.ecomobs.goals.integration.target.TargetGoalRandomPlayer
import com.willfp.ecomobs.goals.integration.target.TargetGoalTopDamagerPlayer
import com.willfp.ecomobs.mobs.service.TopDamagerService
import java.util.logging.Logger
import wiki.ecohub.game.entity.ai.EntityGoals
import wiki.ecohub.game.entity.ai.TargetGoals

/** The custom AI goals EcoMobs adds, usable under `custom-ai` in any mob config. */
class GoalRegistrations(
    private val logger: Logger,
    private val topDamagers: TopDamagerService
) {
    fun registerAll() {
        EntityGoals.register(EntityGoalRandomTeleport.Deserializer(logger))
        TargetGoals.register(TargetGoalClosestPlayer.Deserializer)
        TargetGoals.register(TargetGoalHighestArmorPlayer.Deserializer)
        TargetGoals.register(TargetGoalHighestHealthPlayer.Deserializer)
        TargetGoals.register(TargetGoalLastDamagerPlayer.Deserializer(topDamagers))
        TargetGoals.register(TargetGoalLowestArmorPlayer.Deserializer)
        TargetGoals.register(TargetGoalLowestHealthPlayer.Deserializer)
        TargetGoals.register(TargetGoalMostCrowdedPlayer.Deserializer)
        TargetGoals.register(TargetGoalNotLookingPlayer.Deserializer)
        TargetGoals.register(TargetGoalRandomPlayer.Deserializer)
        TargetGoals.register(TargetGoalTopDamagerPlayer.Deserializer(topDamagers))
    }
}
