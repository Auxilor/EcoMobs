package wiki.ecohub.ecomobs.spawners.ui

import wiki.ecohub.ecomobs.spawners.service.SpawnerStackSettings
import wiki.ecohub.ecomobs.spawners.service.VanillaSpawnerDefaults
import wiki.ecohub.ecomobs.spawners.service.spawner
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.game.item.FastItemStack
import wiki.ecohub.game.item.fast
import wiki.ecohub.ui.display.DisplayContext
import wiki.ecohub.ui.display.DisplayModule
import wiki.ecohub.ui.display.DisplayPriority
import wiki.ecohub.ui.text.StringUtils
import wiki.ecohub.ui.text.formatEco

private fun FastItemStack.applySpawnerPlaceholders(
    text: String,
    maxStackSize: Int,
    defaults: VanillaSpawnerDefaults
): String {
    val data = spawner
    val values = data.resolve(defaults)

    return text
        .replace(oldValue = "%mob%", newValue = data.mob.orEmpty())
        .replace(
            oldValue = "%mob_formatted%",
            newValue = StringUtils.toTitleCase(data.mob?.replace(oldValue = "_", newValue = " ").orEmpty())
        )
        .replace(oldValue = "%delay_min%", newValue = values.delayMin.toString())
        .replace(oldValue = "%delay_max%", newValue = values.delayMax.toString())
        .replace(oldValue = "%radius%", newValue = values.spawnRange.toString())
        .replace(oldValue = "%player_range%", newValue = values.playerRange.toString())
        .replace(oldValue = "%count%", newValue = values.spawnCount.toString())
        .replace(oldValue = "%max_nearby%", newValue = values.maxNearby.toString())
        .replace(oldValue = "%pickup%", newValue = values.pickup)
        .replace(oldValue = "%particle%", newValue = data.particleAnim ?: "none")
        .replace(oldValue = "%explosion_proof%", newValue = data.explosionProof.toString())
        .replace(oldValue = "%no_ai%", newValue = data.noAI.toString())
        .replace(oldValue = "%size%", newValue = data.stackSize.toString())
        .replace(oldValue = "%max_stack_size%", newValue = maxStackSize.toString())
}

class SpawnerItemDisplay(
    private val plugin: EcoPlugin,
    private val stackSettings: SpawnerStackSettings,
    private val defaults: VanillaSpawnerDefaults
) : DisplayModule(plugin, DisplayPriority.LOW) {
    override fun display(context: DisplayContext) {
        if (context.getPlayer() == null) return
        val fis = context.getItemStack().fast()
        if (!fis.spawner.isCustomSpawner) return

        val rawTitle = plugin.configYml.getString("spawner-display.title")
        if (rawTitle.isNotEmpty()) {
            val title = fis.applySpawnerPlaceholders(rawTitle, stackSettings.maxSizeFor(fis.spawner.mob), defaults)
            fis.setDisplayName(title.formatEco(context.getPlaceholderContext()))
        }

        context.getLore().prepend(
            (plugin.configYml.getStrings("spawner-display.lore") +
                    if (fis.spawner.stackSize > 1) {
                        plugin.configYml.getStrings("spawner-display.stacked-lore")
                    } else {
                        emptyList()
                    })
                .map { fis.applySpawnerPlaceholders(it, stackSettings.maxSizeFor(fis.spawner.mob), defaults) }
                .map { StringUtils.formatToRichComponent(it, context.getPlaceholderContext()) }
        )
    }
}
