package wiki.ecohub.ecomobs.mobs.integration.placeholders

import wiki.ecohub.ecomobs.mobs.service.LivingMob
import wiki.ecohub.core.stdlib.toNiceString
import wiki.ecohub.game.entity.getAttributeValue

private const val PERCENT = 100

object MobPlaceholderHealthPercent : MobPlaceholder("health_percent") {
    override fun getValue(mob: LivingMob): String {
        val health = mob.entity.health
        val maxHealth = mob.entity.getAttributeValue("minecraft:max_health") ?: return "0"

        return (health / maxHealth * PERCENT).toNiceString()
    }
}
