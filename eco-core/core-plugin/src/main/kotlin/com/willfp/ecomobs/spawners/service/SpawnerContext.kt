package com.willfp.ecomobs.spawners.service

import com.willfp.ecomobs.core.event.EventDispatcher
import com.willfp.ecomobs.mobs.service.MobService
import wiki.ecohub.core.plugin.EcoPlugin

/** What every part of spawner handling shares. */
class SpawnerContext(
    val plugin: EcoPlugin,
    val mobs: MobService,
    val events: EventDispatcher,
    val settings: SpawnerSettings,
    val stackSettings: SpawnerStackSettings,
    val animations: SpawnerAnimations
)
