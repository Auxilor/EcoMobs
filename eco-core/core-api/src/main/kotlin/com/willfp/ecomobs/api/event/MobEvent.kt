package com.willfp.ecomobs.api.event

import com.willfp.ecomobs.api.mob.LivingMob

/**
 * An event about a living EcoMob.
 */
interface MobEvent {
    /**
     * The mob the event is about.
     */
    val mob: LivingMob
}
