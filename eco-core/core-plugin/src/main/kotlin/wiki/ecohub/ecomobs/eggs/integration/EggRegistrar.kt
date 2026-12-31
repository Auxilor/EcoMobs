package wiki.ecohub.ecomobs.eggs.integration

import wiki.ecohub.ecomobs.eggs.service.ecoMobEggId
import wiki.ecohub.ecomobs.mobs.service.EcoMob
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.game.item.CustomItem
import wiki.ecohub.game.item.fast
import wiki.ecohub.game.lookup.LookupKey
import wiki.ecohub.modules.recipe.crafting.Recipes

/** Registers each mob's spawn egg as a custom item, and its recipe if it can be crafted. */
class EggRegistrar(
    private val plugin: EcoPlugin
) {
    fun register(mobs: Collection<EcoMob>) {
        for (mob in mobs) {
            val egg = mob.spawnEgg ?: continue
            val item = egg.item.baseItem

            @LookupKey("ecomobs:<id>_spawn_egg")
            CustomItem(
                plugin.createNamespacedKey("${mob.id}_spawn_egg"),
                { it.fast().ecoMobEggId == mob.id },
                item
            ).register()

            val recipe = egg.recipe

            if (recipe != null) {
                Recipes.createAndRegisterRecipe(
                    plugin,
                    "${mob.id}_spawn_egg",
                    item,
                    recipe.shape,
                    recipe.permission,
                    recipe.isShapeless
                )
            }
        }
    }
}
