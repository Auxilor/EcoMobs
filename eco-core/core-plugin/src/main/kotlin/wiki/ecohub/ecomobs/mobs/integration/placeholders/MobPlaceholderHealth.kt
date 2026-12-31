package wiki.ecohub.ecomobs.mobs.integration.placeholders

import wiki.ecohub.ecomobs.mobs.service.LivingMob
import wiki.ecohub.core.stdlib.toNiceString

object MobPlaceholderHealth : MobPlaceholder("health") {
    override fun getValue(mob: LivingMob): String = mob.entity.health.toNiceString()
}
