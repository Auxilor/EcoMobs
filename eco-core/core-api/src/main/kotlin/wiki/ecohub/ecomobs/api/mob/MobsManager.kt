package wiki.ecohub.ecomobs.api.mob

import org.bukkit.entity.Mob

/** The configured mobs, and the mobs of theirs alive in the world. */
interface MobsManager {
    /** Every mob, sorted by ID. */
    fun getMobs(): Collection<EcoMob>

    /** The mob with [id], or null if there is none. */
    fun getMob(id: String): EcoMob?

    /** The mob [entity] is, or null if it is not an EcoMob. */
    fun getMob(entity: Mob): EcoMob?

    /** The living mob [entity] is, or null if it is not an EcoMob. */
    fun getLivingMob(entity: Mob): LivingMob?
}
