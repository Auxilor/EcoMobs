package com.willfp.ecomobs.mobs.integration.placeholders

import com.willfp.ecomobs.mobs.service.LivingMob

object MobPlaceholderMaxStages : MobPlaceholder("max_stages") {
    override fun getValue(mob: LivingMob): String = mob.mob.damageStages.size.toString()
}
