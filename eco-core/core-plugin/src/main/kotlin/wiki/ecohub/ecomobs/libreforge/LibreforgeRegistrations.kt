package wiki.ecohub.ecomobs.libreforge

import wiki.ecohub.ecomobs.libreforge.triggers.TriggerBreakSpawner
import wiki.ecohub.ecomobs.libreforge.triggers.TriggerBuildTotem
import wiki.ecohub.ecomobs.libreforge.triggers.TriggerDamageMob
import wiki.ecohub.ecomobs.libreforge.triggers.TriggerMobDrops
import wiki.ecohub.ecomobs.libreforge.triggers.TriggerPlaceSpawner
import wiki.ecohub.ecomobs.libreforge.triggers.TriggerPlaceholderTopDamagers
import wiki.ecohub.ecomobs.libreforge.triggers.TriggerSpawnerSpawn
import wiki.ecohub.ecomobs.libreforge.triggers.TriggerStackDeath
import wiki.ecohub.ecomobs.libreforge.triggers.TriggerStackMerge
import wiki.ecohub.ecomobs.libreforge.triggers.TriggerStackSpawner
import wiki.ecohub.ecomobs.libreforge.triggers.TriggerStageChange
import wiki.ecohub.ecomobs.libreforge.triggers.TriggerUnstackSpawner
import wiki.ecohub.ecomobs.libreforge.triggers.TriggerUseSpawnEgg
import wiki.ecohub.ecomobs.mobs.service.MobService
import wiki.ecohub.ecomobs.mobs.service.TopDamagerService
import wiki.ecohub.rules.trigger.Triggers
import wiki.ecohub.rules.trigger.placeholder.TriggerPlaceholders

/**
 * The triggers EcoMobs adds to libreforge, so effects in any libreforge plugin can
 * listen for them.
 *
 * Triggers are only enabled once a config asks for one by ID, so registering them all
 * up front costs nothing.
 */
class LibreforgeRegistrations(
    private val mobs: MobService,
    private val topDamagers: TopDamagerService
) {
    fun registerAll() {
        Triggers.register(TriggerBreakSpawner)
        Triggers.register(TriggerBuildTotem)
        Triggers.register(TriggerDamageMob)
        Triggers.register(TriggerMobDrops)
        Triggers.register(TriggerPlaceSpawner)
        Triggers.register(TriggerSpawnerSpawn)
        Triggers.register(TriggerStackDeath)
        Triggers.register(TriggerStackMerge)
        Triggers.register(TriggerStackSpawner)
        Triggers.register(TriggerStageChange)
        Triggers.register(TriggerUnstackSpawner)
        Triggers.register(TriggerUseSpawnEgg)
        TriggerPlaceholders.register(TriggerPlaceholderTopDamagers(mobs, topDamagers))
    }
}
