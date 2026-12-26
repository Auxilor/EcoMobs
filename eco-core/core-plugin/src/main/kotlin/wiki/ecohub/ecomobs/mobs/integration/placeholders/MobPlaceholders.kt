package wiki.ecohub.ecomobs.mobs.integration.placeholders

import wiki.ecohub.ecomobs.mobs.service.LivingMob
import wiki.ecohub.ecomobs.stages.service.DamageStageModes

/** Every placeholder a living mob has. */
class MobPlaceholders {
    private val placeholders: List<MobPlaceholder> = listOf(
        MobPlaceholderHealth,
        MobPlaceholderMaxHealth,
        MobPlaceholderHealthPercent,
        MobPlaceholderStage,
        MobPlaceholderMaxStages,
        MobPlaceholderStagePercent,
        MobPlaceholderTime,
        MobPlaceholderNearbyPlayers,
        MobPlaceholderAttackers
    ) + DamageStageModes.all().flatMap { it.progressPlaceholders() }

    fun all(): List<MobPlaceholder> = placeholders

    /** [text] with every `%<id>%` replaced by its value for [mob]. */
    fun format(text: String, mob: LivingMob): String =
        placeholders.fold(text) { formatted, placeholder ->
            val token = "%${placeholder.id}%"
            if (token in formatted) {
                formatted.replace(oldValue = token, newValue = placeholder.getValue(mob))
            } else {
                formatted
            }
        }
}
