package com.willfp.ecomobs.libreforge

import com.willfp.ecomobs.libreforge.triggers.TriggerBreakSpawner
import com.willfp.ecomobs.libreforge.triggers.TriggerBuildTotem
import com.willfp.ecomobs.libreforge.triggers.TriggerDamageMob
import com.willfp.ecomobs.libreforge.triggers.TriggerMobDrops
import com.willfp.ecomobs.libreforge.triggers.TriggerPlaceSpawner
import com.willfp.ecomobs.libreforge.triggers.TriggerPlaceholderTopDamagers
import com.willfp.ecomobs.libreforge.triggers.TriggerSpawnerSpawn
import com.willfp.ecomobs.libreforge.triggers.TriggerStackDeath
import com.willfp.ecomobs.libreforge.triggers.TriggerStackMerge
import com.willfp.ecomobs.libreforge.triggers.TriggerStackSpawner
import com.willfp.ecomobs.libreforge.triggers.TriggerStageChange
import com.willfp.ecomobs.libreforge.triggers.TriggerUnstackSpawner
import com.willfp.ecomobs.libreforge.triggers.TriggerUseSpawnEgg
import com.willfp.ecomobs.mobs.service.MobService
import com.willfp.ecomobs.mobs.service.TopDamagerService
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
