package com.willfp.ecomobs.categories.service.spawning

import com.willfp.ecomobs.categories.model.CustomSpawningSettings
import com.willfp.ecomobs.categories.service.MobCategory
import com.willfp.ecomobs.mobs.service.EcoMob
import wiki.ecohub.core.plugin.EcoPlugin

/** What a spawn method needs from the rest of the plugin. */
class SpawningContext(
    val plugin: EcoPlugin,
    val spawnPoints: SpawnPointGenerator,
    val settings: () -> CustomSpawningSettings,
    val mobsIn: (MobCategory) -> List<EcoMob>
)
