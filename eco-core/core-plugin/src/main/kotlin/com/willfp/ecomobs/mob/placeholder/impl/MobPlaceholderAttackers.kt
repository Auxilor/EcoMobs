package com.willfp.ecomobs.mob.placeholder.impl

import com.willfp.ecomobs.mob.LivingMob
import com.willfp.ecomobs.mob.placeholder.MobPlaceholder
import com.willfp.ecomobs.plugin

object MobPlaceholderAttackers : MobPlaceholder("attackers") {
    override fun getValue(mob: LivingMob): String =
        plugin.topDamagerHandler.getDamagers(mob.entity).size.toString()
}
