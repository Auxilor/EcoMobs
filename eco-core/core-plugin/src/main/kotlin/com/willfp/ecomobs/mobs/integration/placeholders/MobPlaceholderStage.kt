package com.willfp.ecomobs.mobs.integration.placeholders

import com.willfp.ecomobs.mobs.service.LivingMob

object MobPlaceholderStage : MobPlaceholder("stage") {
    override fun getValue(mob: LivingMob): String {
        return mob.damageStageNumber.toString()
    }
}
