package wiki.ecohub.ecomobs.goals.integration.target

import wiki.ecohub.config.ArgType
import wiki.ecohub.config.Config
import wiki.ecohub.config.arguments
import wiki.ecohub.core.platform.namespacedKeyOf
import wiki.ecohub.ecomobs.mobs.service.TopDamagerService

private const val DEFAULT_CROWD_RADIUS = 5.0

object ClosestPlayerDeserializer :
    PlayerTargetDeserializer<TargetGoalClosestPlayer>(namespacedKeyOf("ecomobs:closest_player")) {
    override val description = "Makes a mob target the closest player in range."

    override fun create(range: Double, interval: Int, config: Config): TargetGoalClosestPlayer =
        TargetGoalClosestPlayer(range, interval)
}

object HighestArmorPlayerDeserializer :
    PlayerTargetDeserializer<TargetGoalHighestArmorPlayer>(namespacedKeyOf("ecomobs:highest_armor_player")) {
    override val description = "Makes a mob target the player in range with the highest armor."

    override fun create(range: Double, interval: Int, config: Config): TargetGoalHighestArmorPlayer =
        TargetGoalHighestArmorPlayer(range, interval)
}

object HighestHealthPlayerDeserializer :
    PlayerTargetDeserializer<TargetGoalHighestHealthPlayer>(namespacedKeyOf("ecomobs:highest_health_player")) {
    override val description = "Makes a mob target the player in range with the highest health."

    override fun create(range: Double, interval: Int, config: Config): TargetGoalHighestHealthPlayer =
        TargetGoalHighestHealthPlayer(range, interval)
}

class LastDamagerPlayerDeserializer(private val topDamagers: TopDamagerService) :
    PlayerTargetDeserializer<TargetGoalLastDamagerPlayer>(namespacedKeyOf("ecomobs:last_damager_player")) {
    override val description = "Makes a mob target the player who damaged it last, if they are in range."

    override fun create(range: Double, interval: Int, config: Config): TargetGoalLastDamagerPlayer =
        TargetGoalLastDamagerPlayer(range, interval, topDamagers)
}

object LowestArmorPlayerDeserializer :
    PlayerTargetDeserializer<TargetGoalLowestArmorPlayer>(namespacedKeyOf("ecomobs:lowest_armor_player")) {
    override val description = "Makes a mob target the player in range with the lowest armor."

    override fun create(range: Double, interval: Int, config: Config): TargetGoalLowestArmorPlayer =
        TargetGoalLowestArmorPlayer(range, interval)
}

object LowestHealthPlayerDeserializer :
    PlayerTargetDeserializer<TargetGoalLowestHealthPlayer>(namespacedKeyOf("ecomobs:lowest_health_player")) {
    override val description = "Makes a mob target the player in range with the lowest health."

    override fun create(range: Double, interval: Int, config: Config): TargetGoalLowestHealthPlayer =
        TargetGoalLowestHealthPlayer(range, interval)
}

object MostCrowdedPlayerDeserializer :
    PlayerTargetDeserializer<TargetGoalMostCrowdedPlayer>(namespacedKeyOf("ecomobs:most_crowded_player")) {
    override val description = "Makes a mob target the player in range with the most other players near them."

    override val arguments = arguments {
        optional(
            name = "range",
            description = "The distance to scan for players.",
            type = ArgType.DOUBLE,
            default = "40",
            example = "40"
        )
        optional(
            name = "interval",
            description = "The time to wait between choosing a target, in ticks.",
            type = ArgType.INT,
            default = "10",
            example = "10"
        )
        optional(
            name = "radius",
            description = "The distance to count other players within.",
            type = ArgType.DOUBLE,
            default = "5",
            example = "5"
        )
    }

    override fun create(range: Double, interval: Int, config: Config): TargetGoalMostCrowdedPlayer {
        val radius = config.getDoubleOrNull("radius") ?: DEFAULT_CROWD_RADIUS

        return TargetGoalMostCrowdedPlayer(range, interval, radius.coerceAtLeast(1.0))
    }
}

object NotLookingPlayerDeserializer :
    PlayerTargetDeserializer<TargetGoalNotLookingPlayer>(namespacedKeyOf("ecomobs:not_looking_player")) {
    override val description = "Makes a mob target the closest player in range who is facing away from it."

    override fun create(range: Double, interval: Int, config: Config): TargetGoalNotLookingPlayer =
        TargetGoalNotLookingPlayer(range, interval)
}

object RandomPlayerDeserializer :
    PlayerTargetDeserializer<TargetGoalRandomPlayer>(namespacedKeyOf("ecomobs:random_player")) {
    override val description = "Makes a mob target a random player in range, chosen again every interval."

    override fun create(range: Double, interval: Int, config: Config): TargetGoalRandomPlayer =
        TargetGoalRandomPlayer(range, interval)
}

class TopDamagerPlayerDeserializer(private val topDamagers: TopDamagerService) :
    PlayerTargetDeserializer<TargetGoalTopDamagerPlayer>(namespacedKeyOf("ecomobs:top_damager_player")) {
    override val description = "Makes a mob target the player in range who has dealt it the most damage."

    override fun create(range: Double, interval: Int, config: Config): TargetGoalTopDamagerPlayer =
        TargetGoalTopDamagerPlayer(range, interval, topDamagers)
}
