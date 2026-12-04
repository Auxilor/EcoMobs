package com.willfp.ecomobs.spawners.ui

import com.willfp.ecomobs.spawners.service.SpawnerStackSettings
import com.willfp.ecomobs.spawners.service.VanillaSpawnerDefaults
import com.willfp.ecomobs.spawners.service.spawner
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
        .replace("%mob%", data.mob ?: "")
        .replace("%mob_formatted%", StringUtils.toTitleCase(data.mob?.replace("_", " ").orEmpty()))
        .replace("%delay_min%", values.delayMin.toString())
        .replace("%delay_max%", values.delayMax.toString())
        .replace("%radius%", values.spawnRange.toString())
        .replace("%player_range%", values.playerRange.toString())
        .replace("%count%", values.spawnCount.toString())
        .replace("%max_nearby%", values.maxNearby.toString())
        .replace("%pickup%", values.pickup)
        .replace("%particle%", data.particleAnim ?: "none")
        .replace("%explosion_proof%", data.explosionProof.toString())
        .replace("%no_ai%", data.noAI.toString())
        .replace("%size%", data.stackSize.toString())
        .replace("%max_stack_size%", maxStackSize.toString())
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
            val title = fis.applySpawnerPlaceholders(rawTitle, stackSettings.maxSize, defaults)
            fis.setDisplayName(title.formatEco(context.getPlaceholderContext()))
        }

        context.getLore().prepend(
            (plugin.configYml.getStrings("spawner-display.lore") +
                    if (fis.spawner.stackSize > 1) {
                        plugin.configYml.getStrings("spawner-display.stacked-lore")
                    } else {
                        emptyList()
                    })
                .map { fis.applySpawnerPlaceholders(it, stackSettings.maxSize, defaults) }
                .map { StringUtils.formatToRichComponent(it, context.getPlaceholderContext()) }
        )
    }
}
