package com.willfp.ecomobs.mobs.integration.placeholders

import com.willfp.ecomobs.mobs.service.LivingMob
import wiki.ecohub.core.stdlib.toNiceString
import wiki.ecohub.game.entity.getAttributeValue

object MobPlaceholderMaxHealth : MobPlaceholder("max_health") {
    override fun getValue(mob: LivingMob): String =
        mob.entity.getAttributeValue("minecraft:max_health").toNiceString()
}
