package wiki.ecohub.ecomobs.goals.integration

import java.util.logging.Logger
import wiki.ecohub.ecomobs.goals.integration.entity.RandomTeleportDeserializer
import wiki.ecohub.ecomobs.goals.integration.target.ClosestPlayerDeserializer
import wiki.ecohub.ecomobs.goals.integration.target.HighestArmorPlayerDeserializer
import wiki.ecohub.ecomobs.goals.integration.target.HighestHealthPlayerDeserializer
import wiki.ecohub.ecomobs.goals.integration.target.LastDamagerPlayerDeserializer
import wiki.ecohub.ecomobs.goals.integration.target.LowestArmorPlayerDeserializer
import wiki.ecohub.ecomobs.goals.integration.target.LowestHealthPlayerDeserializer
import wiki.ecohub.ecomobs.goals.integration.target.MostCrowdedPlayerDeserializer
import wiki.ecohub.ecomobs.goals.integration.target.NotLookingPlayerDeserializer
import wiki.ecohub.ecomobs.goals.integration.target.RandomPlayerDeserializer
import wiki.ecohub.ecomobs.goals.integration.target.TopDamagerPlayerDeserializer
import wiki.ecohub.ecomobs.mobs.service.TopDamagerService
import wiki.ecohub.game.entity.ai.EntityGoals
import wiki.ecohub.game.entity.ai.TargetGoals

/** The custom AI goals EcoMobs adds, usable under `custom-ai` in any mob config. */
class GoalRegistrations(
    private val logger: Logger,
    private val topDamagers: TopDamagerService
) {
    fun registerAll() {
        EntityGoals.register(RandomTeleportDeserializer(logger))
        TargetGoals.register(ClosestPlayerDeserializer)
        TargetGoals.register(HighestArmorPlayerDeserializer)
        TargetGoals.register(HighestHealthPlayerDeserializer)
        TargetGoals.register(LastDamagerPlayerDeserializer(topDamagers))
        TargetGoals.register(LowestArmorPlayerDeserializer)
        TargetGoals.register(LowestHealthPlayerDeserializer)
        TargetGoals.register(MostCrowdedPlayerDeserializer)
        TargetGoals.register(NotLookingPlayerDeserializer)
        TargetGoals.register(RandomPlayerDeserializer)
        TargetGoals.register(TopDamagerPlayerDeserializer(topDamagers))
    }
}
