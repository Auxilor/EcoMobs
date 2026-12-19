package wiki.ecohub.ecomobs.stages.service

import wiki.ecohub.ecomobs.mobs.service.LivingMob
import wiki.ecohub.ecomobs.mobs.service.TickHandler
import wiki.ecohub.game.entity.getAttributeValue

/** Keeps a staged mob's health in step with its progress through the stages. */
class TickHandlerDamageStages : TickHandler {
    /**
     * Safety net for a lethal hit that was absorbed anyway, e.g. Resistance V.
     *
     * The 0.01 floor stops floating-point drift from killing the mob a hit early; the
     * ceiling stops setHealth throwing if progress ever goes negative.
     */
    override fun tick(mob: LivingMob, tick: Int) {
        val tracker = mob.stageTracker
        val entity = mob.entity
        val maxHealth = if (tick % 2 == 0 && tracker != null && entity.isValid) {
            entity.getAttributeValue("minecraft:max_health")
        } else {
            null
        }

        if (tracker != null && maxHealth != null) {
            entity.health = if (tracker.isFinished) {
                0.0
            } else {
                (maxHealth * (1 - tracker.progress)).coerceIn(minimumValue = 0.01, maximumValue = maxHealth)
            }
        }
    }
}
