package wiki.ecohub.ecomobs.categories.integration

import wiki.ecohub.ecomobs.categories.model.SpawnPointType
import wiki.ecohub.ecomobs.categories.service.MobCategory
import wiki.ecohub.ecomobs.categories.service.spawning.SpawnMethod
import wiki.ecohub.ecomobs.categories.service.spawning.SpawnMethodCustom
import wiki.ecohub.ecomobs.categories.service.spawning.SpawnMethodNone
import wiki.ecohub.ecomobs.categories.service.spawning.SpawnMethodReplace
import wiki.ecohub.ecomobs.categories.service.spawning.SpawningContext
import wiki.ecohub.ecomobs.core.error.LoadContext
import wiki.ecohub.ecomobs.core.registry.ConfigLoader
import org.bukkit.entity.EntityType
import wiki.ecohub.config.Config
import wiki.ecohub.core.enumValueOfOrNull
import wiki.ecohub.rules.condition.Conditions

/** Reads one file in the `categories` folder. */
class CategoryLoader(
    private val context: SpawningContext
) : ConfigLoader<MobCategory> {
    override fun load(id: String, config: Config, context: LoadContext): MobCategory? {
        val category = MobCategory(id, config.getBool("persistent"), this.context.mobsIn)

        val type = config.getString("spawning.type")
        val spawningConfig = config.getSubsection("spawning.$type")

        category.spawnMethod = when (type) {
            "none" -> SpawnMethodNone()
            "replace" -> replace(category, spawningConfig)
            "custom" -> custom(category, spawningConfig, context.with("spawning").with(type))
            else -> return context.required(value = null, param = "spawning.type", message = "Invalid spawning type")
        }

        return category
    }

    private fun replace(category: MobCategory, config: Config): SpawnMethod = SpawnMethodReplace(
        context.plugin,
        config.getStrings("replace").mapNotNull { enumValueOfOrNull<EntityType>(it.uppercase()) }.toSet(),
        config.getDouble("chance")
    ) { category.mobs }

    private fun custom(category: MobCategory, config: Config, loadContext: LoadContext): SpawnMethod =
        SpawnMethodCustom(
            context,
            config.getStrings("spawn-types").mapNotNull { enumValueOfOrNull<SpawnPointType>(it.uppercase()) }.toSet(),
            Conditions.compile(config.getSubsections("conditions"), loadContext.violationContext.with("conditions")),
            config.getDouble("chance")
        ) { category.mobs }
}
