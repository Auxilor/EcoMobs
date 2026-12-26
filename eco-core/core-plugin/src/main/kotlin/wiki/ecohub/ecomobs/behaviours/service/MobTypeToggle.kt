package wiki.ecohub.ecomobs.behaviours.service

import org.bukkit.entity.EntityType

/** A vanilla behaviour switched off for some mob types. */
data class MobTypeToggle(
    val enabled: Boolean,
    val mobs: Set<EntityType>
) {
    fun appliesTo(type: EntityType): Boolean = enabled && type in mobs

    companion object {
        val OFF = MobTypeToggle(false, emptySet())
    }
}
