package wiki.ecohub.ecomobs.mobs.service

import wiki.ecohub.ecomobs.api.event.EcoMobLifespanExpireEvent
import wiki.ecohub.ecomobs.core.event.EventDispatcher

/** Despawns the mob once its lifespan runs out. */
class TickHandlerLifespan(
    private val events: EventDispatcher
) : TickHandler {
    override fun tick(mob: LivingMob, tick: Int) {
        if (mob.ticksLeft > 0) {
            return
        }

        if (!events.dispatch(EcoMobLifespanExpireEvent(mob))) {
            return
        }

        mob.despawn()
    }
}
