package wiki.ecohub.ecomobs.api.category

import wiki.ecohub.ecomobs.api.mob.EcoMob

/** A group of mobs that share a way of spawning naturally. */
interface MobCategory {
    /**
     * The category's ID.
     */
    val id: String

    /** The mobs in this category. */
    val mobs: List<EcoMob>

    /** Whether the mobs in this category never despawn. */
    val isPersistent: Boolean
}
