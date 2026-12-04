package com.willfp.ecomobs.mobs.integration.placeholders

import com.willfp.ecomobs.mobs.service.LivingMob

/** A value about a living mob, shown as `%<id>%` in its display name and effects. */
abstract class MobPlaceholder(
    val id: String
) {
    abstract fun getValue(mob: LivingMob): String
}
