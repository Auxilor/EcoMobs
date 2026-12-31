package wiki.ecohub.ecomobs.core.api

import wiki.ecohub.ecomobs.api.EcoMobsApi
import wiki.ecohub.ecomobs.api.category.MobCategoriesManager
import wiki.ecohub.ecomobs.api.mob.MobsManager
import wiki.ecohub.ecomobs.api.schedule.ScheduledSpawnsManager
import wiki.ecohub.ecomobs.api.spawner.SpawnersManager
import wiki.ecohub.ecomobs.api.stack.StacksManager

/** The API, as registered with the services manager. */
class EcoMobsServices(
    override val mobs: MobsManager,
    override val categories: MobCategoriesManager,
    override val spawners: SpawnersManager,
    override val stacks: StacksManager,
    override val schedules: ScheduledSpawnsManager
) : EcoMobsApi
