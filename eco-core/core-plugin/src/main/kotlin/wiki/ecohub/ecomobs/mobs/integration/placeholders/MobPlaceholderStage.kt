package wiki.ecohub.ecomobs.mobs.integration.placeholders

import wiki.ecohub.ecomobs.mobs.service.LivingMob

object MobPlaceholderStage : MobPlaceholder("stage") {
    override fun getValue(mob: LivingMob): String = mob.damageStageNumber.toString()
}
