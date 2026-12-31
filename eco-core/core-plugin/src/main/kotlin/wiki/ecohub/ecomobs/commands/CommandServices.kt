package wiki.ecohub.ecomobs.commands

import wiki.ecohub.ecomobs.mobs.service.MobService
import wiki.ecohub.ecomobs.scheduled.service.ScheduledSpawnState
import wiki.ecohub.ecomobs.spawners.integration.SpawnerComponents
import wiki.ecohub.core.plugin.EcoPlugin

/** What the commands read and change. */
class CommandServices(
    val plugin: EcoPlugin,
    val mobs: MobService,
    val schedules: ScheduledSpawnState,
    val spawners: SpawnerComponents
)
