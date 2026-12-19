package wiki.ecohub.ecomobs.eggs.ui

import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.ecomobs.mobs.service.MobService
import wiki.ecohub.ecomobs.eggs.service.ecoMobEggId
import wiki.ecohub.game.item.fast
import wiki.ecohub.rules.holder.BlankHolder
import wiki.ecohub.rules.holder.ItemProvidedHolder
import wiki.ecohub.ui.display.DisplayContext
import wiki.ecohub.ui.display.DisplayModule
import wiki.ecohub.ui.display.DisplayPriority

/** Shows a spawn egg's name and lore. */
class SpawnEggDisplay(
    plugin: EcoPlugin,
    private val mobs: MobService
) : DisplayModule(
    plugin,
    DisplayPriority.LOW
) {
    override fun display(context: DisplayContext) {
        val player = context.getPlayer() ?: return
        val mobId = context.getItemStack().fast().ecoMobEggId
        val egg = mobId?.let { mobs.getMob(it) }?.spawnEgg ?: return

        egg.item.display(context, player, ItemProvidedHolder(BlankHolder, context.getItemStack()))
    }
}
