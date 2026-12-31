package wiki.ecohub.ecomobs.api.spawner

import org.bukkit.block.Block
import org.bukkit.inventory.ItemStack

/** Spawner blocks and spawner items. */
interface SpawnersManager {
    /**
     * The settings of the spawner at [block], or null if it is not a spawner.
     *
     * Reads the block state, so call it on the thread that owns the block's region.
     */
    fun getSettings(block: Block): SpawnerSettings?

    /** The settings of the spawner item [item], or null if it is not an EcoMobs spawner item. */
    fun getSettings(item: ItemStack): SpawnerSettings?

    /** A new spawner item for the mob with [mobId], with every other setting left at its default. */
    fun createItem(mobId: String): ItemStack
}
