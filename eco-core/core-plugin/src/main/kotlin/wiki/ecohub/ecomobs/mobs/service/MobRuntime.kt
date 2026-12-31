package wiki.ecohub.ecomobs.mobs.service

import wiki.ecohub.ecomobs.core.event.EventDispatcher
import wiki.ecohub.ecomobs.mobs.integration.placeholders.MobPlaceholders
import wiki.ecohub.core.plugin.EcoPlugin

/** What a spawned mob needs from the plugin while it is alive. */
class MobRuntime(
    val plugin: EcoPlugin,
    val topDamagers: TopDamagerService,
    val placeholders: MobPlaceholders,
    val events: EventDispatcher
)
