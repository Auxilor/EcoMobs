package wiki.ecohub.ecomobs.mobs.integration.placeholders

import wiki.ecohub.ecomobs.mobs.service.LivingMob
import java.util.Locale

private const val TICKS_PER_SECOND = 20
private const val SECONDS_PER_MINUTE = 60

object MobPlaceholderTime : MobPlaceholder("time") {
    override fun getValue(mob: LivingMob): String {
        val ticksLeft = mob.ticksLeft
        val secondsLeft = ticksLeft / TICKS_PER_SECOND

        return String.format(Locale.ROOT, "%d:%02d", secondsLeft / SECONDS_PER_MINUTE, secondsLeft % SECONDS_PER_MINUTE)
    }
}
