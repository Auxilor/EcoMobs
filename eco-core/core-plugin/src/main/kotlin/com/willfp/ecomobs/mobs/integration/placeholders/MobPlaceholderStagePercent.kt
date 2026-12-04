package com.willfp.ecomobs.mobs.integration.placeholders

import com.willfp.ecomobs.mobs.service.LivingMob
import wiki.ecohub.core.stdlib.toNiceString

object MobPlaceholderStagePercent : MobPlaceholder("stage_percent") {
    override fun getValue(mob: LivingMob): String {
        return (mob.damageStageProgress * 100).toNiceString()
    }
}
