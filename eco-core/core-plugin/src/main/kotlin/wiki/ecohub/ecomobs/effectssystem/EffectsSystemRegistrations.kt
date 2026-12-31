package wiki.ecohub.ecomobs.effectssystem

import wiki.ecohub.ecomobs.effectssystem.triggers.TriggerBreakSpawner
import wiki.ecohub.ecomobs.effectssystem.triggers.TriggerBuildTotem
import wiki.ecohub.ecomobs.effectssystem.triggers.TriggerDamageMob
import wiki.ecohub.ecomobs.effectssystem.triggers.TriggerMobDrops
import wiki.ecohub.ecomobs.effectssystem.triggers.TriggerPlaceSpawner
import wiki.ecohub.ecomobs.effectssystem.triggers.TriggerPlaceholderTopDamagers
import wiki.ecohub.ecomobs.effectssystem.triggers.TriggerSpawnerSpawn
import wiki.ecohub.ecomobs.effectssystem.triggers.TriggerStackDeath
import wiki.ecohub.ecomobs.effectssystem.triggers.TriggerStackMerge
import wiki.ecohub.ecomobs.effectssystem.triggers.TriggerStackSpawner
import wiki.ecohub.ecomobs.effectssystem.triggers.TriggerStageChange
import wiki.ecohub.ecomobs.effectssystem.triggers.TriggerUnstackSpawner
import wiki.ecohub.ecomobs.effectssystem.triggers.TriggerUseSpawnEgg
import wiki.ecohub.ecomobs.mobs.service.MobService
import wiki.ecohub.ecomobs.mobs.service.TopDamagerService
import wiki.ecohub.rules.trigger.Triggers
import wiki.ecohub.rules.trigger.placeholder.TriggerPlaceholders

/**
 * The triggers EcoMobs adds to the effects system, so effects in any eco plugin can
 * listen for them.
 *
 * Triggers are only enabled once a config asks for one by ID, so registering them all
 * up front costs nothing.
 */
class EffectsSystemRegistrations(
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
