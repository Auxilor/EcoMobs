package wiki.ecohub.ecomobs.behaviours.integration

import wiki.ecohub.ecomobs.behaviours.service.BehaviourSettings
import wiki.ecohub.ecomobs.behaviours.service.MobTypeToggle
import wiki.ecohub.ecomobs.spawners.service.entityTypeOrNull
import java.util.logging.Logger
import wiki.ecohub.config.Config

/** Reads the `sunlight-burning` and `water-sensitivity` sections of config.yml. */
class BehaviourSettingsLoader(
    private val logger: Logger
) {
    fun reload(settings: BehaviourSettings, config: Config) {
        settings.sunlightBurning = load(config, "sunlight-burning")
        settings.sunlightSpawnerMobsOnly = config.getBool("sunlight-burning.spawner-mobs-only")
        settings.waterSensitivity = load(config, "water-sensitivity")
    }

    private fun load(config: Config, section: String): MobTypeToggle = MobTypeToggle(
        config.getBool("$section.enabled"),
        config.getStrings("$section.mobs").mapNotNull { name ->
            entityTypeOrNull(name) ?: run {
                logger.warning("Unknown entity type '$name' in $section.mobs, skipping it.")
                null
            }
        }.toSet()
    )
}
