package com.willfp.ecomobs.commands

import com.willfp.ecomobs.mobs.service.MobService
import com.willfp.ecomobs.scheduled.service.ScheduledSpawnState
import com.willfp.ecomobs.spawners.integration.SpawnerComponents
import wiki.ecohub.core.plugin.EcoPlugin

/** What the commands read and change. */
class CommandServices(
    val plugin: EcoPlugin,
    val mobs: MobService,
    val schedules: ScheduledSpawnState,
    val spawners: SpawnerComponents
)
