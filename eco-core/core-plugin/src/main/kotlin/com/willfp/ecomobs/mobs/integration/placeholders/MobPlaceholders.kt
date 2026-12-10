package com.willfp.ecomobs.mobs.integration.placeholders

import com.willfp.ecomobs.mobs.service.LivingMob
import com.willfp.ecomobs.stages.service.DamageStageModes

/** Every placeholder a living mob has. */
class MobPlaceholders {
    private val placeholders: List<MobPlaceholder> = listOf(
        MobPlaceholderHealth,
        MobPlaceholderMaxHealth,
        MobPlaceholderHealthPercent,
        MobPlaceholderStage,
        MobPlaceholderMaxStages,
        MobPlaceholderStagePercent,
        MobPlaceholderTime
    ) + DamageStageModes.all().flatMap { it.progressPlaceholders() }

    fun all(): List<MobPlaceholder> = placeholders

    /** [text] with every `%<id>%` replaced by its value for [mob]. */
    fun format(text: String, mob: LivingMob): String =
        placeholders.fold(text) { formatted, placeholder ->
            formatted.replace(oldValue = "%${placeholder.id}%", newValue = placeholder.getValue(mob))
        }
}
