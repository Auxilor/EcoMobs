package wiki.ecohub.ecomobs.mobs.integration.placeholders

import wiki.ecohub.ecomobs.mobs.service.LivingMob

object MobPlaceholderMaxStages : MobPlaceholder("max_stages") {
    override fun getValue(mob: LivingMob): String = mob.mob.damageStages.size.toString()
}
