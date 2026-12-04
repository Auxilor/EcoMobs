package com.willfp.ecomobs.core.api

import com.willfp.ecomobs.api.EcoMobsApi
import com.willfp.ecomobs.api.category.MobCategoriesManager
import com.willfp.ecomobs.api.mob.MobsManager

/** The API, as registered with the services manager. */
class EcoMobsServices(
    override val mobs: MobsManager,
    override val categories: MobCategoriesManager
) : EcoMobsApi
