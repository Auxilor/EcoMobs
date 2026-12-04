package com.willfp.ecomobs.mobs.integration.placeholders

import com.willfp.ecomobs.mobs.service.LivingMob

object MobPlaceholderTime : MobPlaceholder("time") {
    override fun getValue(mob: LivingMob): String {
        val ticksLeft = mob.ticksLeft
        val secondsLeft = ticksLeft / 20

        return String.format("%d:%02d", secondsLeft / 60, secondsLeft % 60)
    }
}
