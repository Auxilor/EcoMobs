package wiki.ecohub.ecomobs.api.event

import wiki.ecohub.ecomobs.api.mob.LivingMob

/**
 * An event about a living EcoMob.
 */
interface MobEvent {
    /**
     * The mob the event is about.
     */
    val mob: LivingMob
}
