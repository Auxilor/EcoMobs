package com.willfp.ecomobs.mobs.service

import com.willfp.ecomobs.api.event.EcoMobLifespanExpireEvent
import com.willfp.ecomobs.core.event.EventDispatcher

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
