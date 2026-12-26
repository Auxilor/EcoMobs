package wiki.ecohub.ecomobs.mobs.integration.placeholders

import wiki.ecohub.ecomobs.mobs.service.LivingMob

/** A value about a living mob, shown as `%<id>%` in its display name and effects. */
abstract class MobPlaceholder(
    val id: String
) {
    abstract fun getValue(mob: LivingMob): String
}
