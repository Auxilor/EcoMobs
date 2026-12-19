package wiki.ecohub.ecomobs.mobs.integration.placeholders

import wiki.ecohub.ecomobs.mobs.service.LivingMob
import wiki.ecohub.core.stdlib.toNiceString

private const val PERCENT = 100

object MobPlaceholderStagePercent : MobPlaceholder("stage_percent") {
    override fun getValue(mob: LivingMob): String = (mob.damageStageProgress * PERCENT).toNiceString()
}
