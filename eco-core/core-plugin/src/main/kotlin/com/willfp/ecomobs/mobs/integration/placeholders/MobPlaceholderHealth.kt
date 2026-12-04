package com.willfp.ecomobs.mobs.integration.placeholders

import com.willfp.ecomobs.mobs.service.LivingMob
import wiki.ecohub.core.stdlib.toNiceString

object MobPlaceholderHealth : MobPlaceholder("health") {
    override fun getValue(mob: LivingMob): String {
        return mob.entity.health.toNiceString()
    }
}
