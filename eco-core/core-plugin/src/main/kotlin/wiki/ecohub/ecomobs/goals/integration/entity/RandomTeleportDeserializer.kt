package wiki.ecohub.ecomobs.goals.integration.entity

import java.util.logging.Logger
import wiki.ecohub.config.ArgType
import wiki.ecohub.config.Config
import wiki.ecohub.config.arguments
import wiki.ecohub.core.platform.namespacedKeyOf
import wiki.ecohub.game.entity.ai.EntityGoalDeserializer

/** Reads the random teleport goal, which reports failed teleports to [logger]. */
class RandomTeleportDeserializer(
    private val logger: Logger
) : EntityGoalDeserializer<EntityGoalRandomTeleport>(namespacedKeyOf("ecomobs:random_teleport")) {
    override val description = "Allows a mob to teleport around randomly."

    override val arguments = arguments {
        optional(
            name = "interval",
            description = "The time to wait between teleportation attempts, in ticks.",
            type = ArgType.INT,
            default = "1",
            example = "20"
        )
        optional(
            name = "range",
            description = "The range to teleport within.",
            type = ArgType.INT,
            default = "1",
            example = "8"
        )
    }

    override fun create(config: Config): EntityGoalRandomTeleport = EntityGoalRandomTeleport(
        interval = config.getInt("interval").coerceAtLeast(1),
        range = config.getInt("range").coerceAtLeast(1),
        logger = logger
    )
}
