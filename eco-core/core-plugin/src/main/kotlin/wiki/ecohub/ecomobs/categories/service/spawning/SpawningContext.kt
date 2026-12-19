package wiki.ecohub.ecomobs.categories.service.spawning

import wiki.ecohub.ecomobs.categories.model.CustomSpawningSettings
import wiki.ecohub.ecomobs.categories.service.MobCategory
import wiki.ecohub.ecomobs.mobs.service.EcoMob
import wiki.ecohub.core.plugin.EcoPlugin

/** What a spawn method needs from the rest of the plugin. */
class SpawningContext(
    val plugin: EcoPlugin,
    val spawnPoints: SpawnPointGenerator,
    val settings: () -> CustomSpawningSettings,
    val mobsIn: (MobCategory) -> List<EcoMob>
)
