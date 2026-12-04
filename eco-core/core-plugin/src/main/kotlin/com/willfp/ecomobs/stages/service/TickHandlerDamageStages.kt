package com.willfp.ecomobs.stages.service

import com.willfp.ecomobs.mobs.service.LivingMob
import com.willfp.ecomobs.mobs.service.TickHandler
import wiki.ecohub.game.entity.getAttributeValue

/** Keeps a staged mob's health in step with its progress through the stages. */
class TickHandlerDamageStages : TickHandler {
    override fun tick(mob: LivingMob, tick: Int) {
        if (tick % 2 != 0) {
            return
        }

        val tracker = mob.stageTracker ?: return
        val entity = mob.entity

        if (!entity.isValid) {
            return
        }

        val maxHealth = entity.getAttributeValue("minecraft:max_health") ?: return

        if (tracker.isFinished) {
            // Safety net for a lethal hit that was absorbed anyway, e.g. Resistance V.
            entity.health = 0.0
            return
        }

        // The 0.01 floor stops floating-point drift from killing the mob a hit early; the
        // ceiling stops setHealth throwing if progress ever goes negative.
        entity.health = (maxHealth * (1 - tracker.progress)).coerceIn(0.01, maxHealth)
    }
}
