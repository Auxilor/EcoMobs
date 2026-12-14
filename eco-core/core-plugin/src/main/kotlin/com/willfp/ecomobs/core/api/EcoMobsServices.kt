package com.willfp.ecomobs.core.api

import com.willfp.ecomobs.api.EcoMobsApi
import com.willfp.ecomobs.api.category.MobCategoriesManager
import com.willfp.ecomobs.api.mob.MobsManager
import com.willfp.ecomobs.api.schedule.ScheduledSpawnsManager
import com.willfp.ecomobs.api.spawner.SpawnersManager
import com.willfp.ecomobs.api.stack.StacksManager

/** The API, as registered with the services manager. */
class EcoMobsServices(
    override val mobs: MobsManager,
    override val categories: MobCategoriesManager,
    override val spawners: SpawnersManager,
    override val stacks: StacksManager,
    override val schedules: ScheduledSpawnsManager
) : EcoMobsApi
