package wiki.ecohub.ecomobs.categories.service

import wiki.ecohub.ecomobs.api.category.MobCategory as MobCategoryApi
import wiki.ecohub.ecomobs.categories.service.spawning.SpawnMethod
import wiki.ecohub.ecomobs.mobs.service.EcoMob
import wiki.ecohub.ecomobs.mobs.service.LivingMob

/** A group of mobs that share how they spawn naturally and whether they persist. */
open class MobCategory(
    override val id: String,
    override val isPersistent: Boolean,
    private val mobsIn: (MobCategory) -> List<EcoMob>
) : MobCategoryApi {
    /** Set once, by the loader, as the method needs the category to find its mobs. */
    var spawnMethod: SpawnMethod? = null
        internal set

    override val mobs: List<EcoMob>
        get() = mobsIn(this)

    /** Apply category attributes to [mob]. */
    fun applyToMob(mob: LivingMob) {
        if (isPersistent) {
            mob.entity.isPersistent = true
            mob.entity.removeWhenFarAway = false
        }
    }

    override fun hashCode(): Int = id.hashCode()

    override fun equals(other: Any?): Boolean = other is MobCategory && other.id == this.id
}
