package wiki.ecohub.ecomobs.api.stack

import org.bukkit.entity.Mob

/** Mob stacking, where one entity stands in for several mobs. */
interface StacksManager {
    /** If mob stacking is enabled in the config. */
    val isEnabled: Boolean

    /** How many mobs [entity] stands in for. One for a mob that is not stacked. */
    fun getStackSize(entity: Mob): Int
}
