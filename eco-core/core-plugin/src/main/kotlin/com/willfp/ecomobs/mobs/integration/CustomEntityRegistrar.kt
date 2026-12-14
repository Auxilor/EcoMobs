package com.willfp.ecomobs.mobs.integration

import com.willfp.ecomobs.api.mob.SpawnReason
import com.willfp.ecomobs.mobs.service.EcoMob
import com.willfp.ecomobs.mobs.service.ecoMobId
import org.bukkit.entity.Mob
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.game.entity.CustomEntity

/** Registers each mob as a custom entity, so other plugins can look it up and spawn it. */
class CustomEntityRegistrar(
    private val plugin: EcoPlugin
) {
    fun register(mobs: Collection<EcoMob>) {
        for (mob in mobs) {
            CustomEntity(
                plugin.createNamespacedKey(mob.id),
                { (it as? Mob)?.ecoMobId == mob.id }
            ) {
                mob.spawn(it, SpawnReason.COMMAND)?.entity ?: error("Could not spawn mob ${mob.id}")
            }.register()
        }
    }
}
