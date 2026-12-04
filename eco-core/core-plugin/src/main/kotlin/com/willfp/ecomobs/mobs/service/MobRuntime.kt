package com.willfp.ecomobs.mobs.service

import com.willfp.ecomobs.core.event.EventDispatcher
import com.willfp.ecomobs.mobs.integration.placeholders.MobPlaceholders
import wiki.ecohub.core.plugin.EcoPlugin

/** What a spawned mob needs from the plugin while it is alive. */
class MobRuntime(
    val plugin: EcoPlugin,
    val topDamagers: TopDamagerService,
    val placeholders: MobPlaceholders,
    val events: EventDispatcher
)
