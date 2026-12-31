package wiki.ecohub.ecomobs.eggs.integration

import wiki.ecohub.ecomobs.core.error.LoadContext
import wiki.ecohub.ecomobs.eggs.service.EggRecipe
import wiki.ecohub.ecomobs.eggs.service.SpawnEgg
import wiki.ecohub.ecomobs.eggs.service.ecoMobEggId
import wiki.ecohub.ecomobs.eggs.ui.BaseItem
import wiki.ecohub.config.Config
import wiki.ecohub.game.item.Items
import wiki.ecohub.game.item.fast
import wiki.ecohub.rules.condition.Conditions

/** Reads the `spawn.egg` section of a mob config. */
object SpawnEggLoader {
    /** The egg, or null if the mob has none. */
    fun load(mobId: String, config: Config, context: LoadContext): SpawnEgg? {
        if (!config.getBool("spawn.egg.enabled")) {
            return null
        }

        val conditions = Conditions.compile(
            config.getSubsections("spawn.egg.conditions"),
            context.violationContext.with("spawn egg conditions")
        )

        val item = Items.lookup(config.getString("spawn.egg.item")).getItem().apply {
            this.fast().ecoMobEggId = mobId
        }

        val recipe = config.getStrings("spawn.egg.recipe")
            .takeIf { config.getBool("spawn.egg.craftable") && it.isNotEmpty() }
            ?.let { recipe ->
                EggRecipe(
                    recipe,
                    config.getStringOrNull("spawn.egg.recipe-permission"),
                    config.getBool("spawn.egg.shapeless")
                )
            }

        return SpawnEgg(
            conditions,
            BaseItem(item, config.getString("spawn.egg.name"), config.getStrings("spawn.egg.lore")),
            recipe
        )
    }
}
