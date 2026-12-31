package wiki.ecohub.ecomobs.totems.integration

import wiki.ecohub.ecomobs.api.mob.SpawnTotem
import wiki.ecohub.ecomobs.core.error.LoadContext
import wiki.ecohub.ecomobs.totems.service.SpawnTotemOptions
import wiki.ecohub.config.Config
import wiki.ecohub.game.item.Items
import wiki.ecohub.rules.condition.Conditions

/** Reads the `spawn.totem` section of a mob config. */
object SpawnTotemLoader {
    /** The totem, or null if the mob has none. */
    fun load(config: Config, context: LoadContext): SpawnTotemOptions? {
        if (!config.getBool("spawn.totem.enabled")) {
            return null
        }

        val conditions = Conditions.compile(
            config.getSubsections("spawn.totem.conditions"),
            context.violationContext.with("spawn totem conditions")
        )

        return SpawnTotemOptions(
            conditions,
            SpawnTotem(
                top = Items.lookup(config.getString("spawn.totem.top")).getItem().type,
                middle = Items.lookup(config.getString("spawn.totem.middle")).getItem().type,
                bottom = Items.lookup(config.getString("spawn.totem.bottom")).getItem().type
            )
        )
    }
}
