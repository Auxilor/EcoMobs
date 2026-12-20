package wiki.ecohub.ecomobs.mobs.integration.placeholders

import wiki.ecohub.ecomobs.mobs.service.LivingMob

object MobPlaceholderAttackers : MobPlaceholder("attackers") {
    override fun getValue(mob: LivingMob): String =
        mob.topDamagers.size.toString()
}
