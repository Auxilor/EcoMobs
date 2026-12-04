package com.willfp.ecomobs.api.event

import com.willfp.ecomobs.api.mob.LivingMob

interface MobEvent {
    val mob: LivingMob
}
