package wiki.ecohub.ecomobs.mobs.integration

import wiki.ecohub.ecomobs.core.error.LoadContext
import wiki.ecohub.ecomobs.mobs.service.ConfiguredGoal
import wiki.ecohub.ecomobs.mobs.service.MobAi
import org.bukkit.NamespacedKey
import wiki.ecohub.config.Config
import wiki.ecohub.config.serial.KeyedDeserializer
import wiki.ecohub.core.platform.safeNamespacedKeyOf
import wiki.ecohub.game.entity.ai.EntityGoal
import wiki.ecohub.game.entity.ai.EntityGoals
import wiki.ecohub.game.entity.ai.Goal
import wiki.ecohub.game.entity.ai.TargetGoal
import wiki.ecohub.game.entity.ai.TargetGoals

/** Reads the `custom-ai` section of a mob config. */
object MobAiLoader {
    /**
     * The goals, or null if any of them is invalid. Entity goals are only read once the
     * target goals are valid, so a file reports its first broken goal rather than every one.
     */
    fun load(config: Config, context: LoadContext): MobAi? {
        val targetGoals = loadGoals<TargetGoal<*>>(
            config.getSubsections("custom-ai.target-goals"),
            context.with("target goals"),
            "Invalid target goal"
        ) { TargetGoals.getByKey(it) }

        val entityGoals = targetGoals?.let { _ ->
            loadGoals<EntityGoal<*>>(
                config.getSubsections("custom-ai.entity-goals"),
                context.with("entity goals"),
                "Invalid entity goal"
            ) { EntityGoals.getByKey(it) }
        }

        return if (targetGoals == null || entityGoals == null) {
            null
        } else {
            MobAi(config.getBool("custom-ai.clear"), targetGoals, entityGoals)
        }
    }

    private fun <T : Goal<*>> loadGoals(
        configs: List<Config>,
        context: LoadContext,
        unknownMessage: String,
        deserializerOf: (NamespacedKey) -> KeyedDeserializer<out T>?
    ): List<ConfiguredGoal<T>>? {
        val goals = mutableListOf<ConfiguredGoal<T>>()

        for (goalConfig in configs) {
            goals += loadGoal(goalConfig, context, unknownMessage, deserializerOf) ?: return null
        }

        return goals
    }

    private fun <T : Goal<*>> loadGoal(
        goalConfig: Config,
        context: LoadContext,
        unknownMessage: String,
        deserializerOf: (NamespacedKey) -> KeyedDeserializer<out T>?
    ): ConfiguredGoal<T>? {
        val key = safeNamespacedKeyOf(goalConfig.getString("key"))
        val deserializer = key?.let(deserializerOf)
        val args = goalConfig.getSubsection("args")
        val goal = deserializer?.deserialize(args)

        return when {
            key == null -> context.required(value = null, param = "key", message = "Invalid goal key")
            deserializer == null -> context.required(value = null, param = "key", message = unknownMessage)
            goal == null -> context.with(deserializer.key.toString())
                .required(value = null, param = "args", message = "$unknownMessage args")
            else -> ConfiguredGoal(goalConfig.getInt("priority"), goal) { deserializer.deserialize(args) }
        }
    }
}
