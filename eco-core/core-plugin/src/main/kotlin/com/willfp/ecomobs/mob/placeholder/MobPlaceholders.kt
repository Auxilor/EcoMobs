package com.willfp.ecomobs.mob.placeholder

import com.willfp.eco.core.registry.Registry
import com.willfp.ecomobs.mob.LivingMob
import com.willfp.ecomobs.mob.placeholder.impl.MobPlaceholderAttackers
import com.willfp.ecomobs.mob.placeholder.impl.MobPlaceholderHealth
import com.willfp.ecomobs.mob.placeholder.impl.MobPlaceholderHealthPercent
import com.willfp.ecomobs.mob.placeholder.impl.MobPlaceholderMaxHealth
import com.willfp.ecomobs.mob.placeholder.impl.MobPlaceholderMaxStages
import com.willfp.ecomobs.mob.placeholder.impl.MobPlaceholderNearbyPlayers
import com.willfp.ecomobs.mob.placeholder.impl.MobPlaceholderStage
import com.willfp.ecomobs.mob.placeholder.impl.MobPlaceholderStagePercent
import com.willfp.ecomobs.mob.placeholder.impl.MobPlaceholderTime
import com.willfp.ecomobs.mob.placeholder.impl.progressPlaceholders
import com.willfp.ecomobs.mob.stage.DamageStageModes

object MobPlaceholders : Registry<MobPlaceholder>() {
    init {
        register(MobPlaceholderHealth)
        register(MobPlaceholderMaxHealth)
        register(MobPlaceholderHealthPercent)
        register(MobPlaceholderStage)
        register(MobPlaceholderMaxStages)
        register(MobPlaceholderStagePercent)
        register(MobPlaceholderTime)
        register(MobPlaceholderNearbyPlayers)
        register(MobPlaceholderAttackers)

        // Every damage stage mode brings its own progress placeholders, so adding a mode
        // never means touching this list.
        for (factory in DamageStageModes.values()) {
            for (placeholder in factory.progressPlaceholders()) {
                register(placeholder)
            }
        }
    }
}

fun String.formatMobPlaceholders(mob: LivingMob): String {
    var string = this
    MobPlaceholders.forEach { placeholder ->
        val token = "%${placeholder.id}%"
        if (token in string) {
            string = string.replace(token, placeholder.getValue(mob))
        }
    }
    return string
}
