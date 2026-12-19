package wiki.ecohub.ecomobs.libreforge.triggers

import wiki.ecohub.ecomobs.mobs.service.MobService
import wiki.ecohub.ecomobs.mobs.service.TopDamagerService
import org.bukkit.entity.Mob
import wiki.ecohub.core.stdlib.NamedValue
import wiki.ecohub.rules.trigger.TriggerData
import wiki.ecohub.rules.trigger.placeholder.TriggerPlaceholder

/**
 * Adds the top damager placeholders to any libreforge trigger whose victim is an EcoMobs
 * mob, so effects in other plugins can read them.
 */
class TriggerPlaceholderTopDamagers(
    private val mobs: MobService,
    private val topDamagers: TopDamagerService
) : TriggerPlaceholder("ecomobs_top_damagers") {
    override fun createPlaceholders(data: TriggerData): Collection<NamedValue> {
        val victim = data.victim as? Mob

        return if (victim == null || mobs.getMob(victim) == null) {
            emptyList()
        } else {
            topDamagers.generatePlaceholders(victim)
        }
    }
}
