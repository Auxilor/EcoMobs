package wiki.ecohub.ecomobs.goals.integration.entity

import java.util.logging.Logger
import wiki.ecohub.config.Config
import wiki.ecohub.config.serial.KeyedDeserializer
import wiki.ecohub.core.platform.namespacedKeyOf

/** Reads the random teleport goal, which reports failed teleports to [logger]. */
class RandomTeleportDeserializer(
    private val logger: Logger
) : KeyedDeserializer<EntityGoalRandomTeleport> {
    override fun getKey() = namespacedKeyOf(namespace = "ecomobs", key = "random_teleport")

    override fun deserialize(config: Config): EntityGoalRandomTeleport = EntityGoalRandomTeleport(
        interval = config.getInt("interval").coerceAtLeast(1),
        range = config.getInt("range").coerceAtLeast(1),
        logger = logger
    )
}
