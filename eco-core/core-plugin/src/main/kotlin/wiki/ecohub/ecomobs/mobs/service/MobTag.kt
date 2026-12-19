package wiki.ecohub.ecomobs.mobs.service

import org.bukkit.entity.Mob
import org.bukkit.persistence.PersistentDataType
import wiki.ecohub.core.platform.namespacedKeyOf

private val mobKey = namespacedKeyOf(namespace = "ecomobs", key = "mob")

/**
 * The ID of the EcoMob this mob is, without looking it up.
 *
 * Everything that only has to tell two mobs apart - stacking above all, which asks per
 * mob per candidate - uses this rather than resolving the mob, as resolving the ID is
 * the expensive half and tells those callers nothing they need.
 */
val Mob.ecoMobId: String?
    get() = persistentDataContainer.get(mobKey, PersistentDataType.STRING)

/** Marks this mob as the EcoMob with [id], or as a plain mob again with null. */
fun Mob.setEcoMobId(id: String?) {
    if (id == null) {
        persistentDataContainer.remove(mobKey)
    } else {
        persistentDataContainer.set(mobKey, PersistentDataType.STRING, id)
    }
}
