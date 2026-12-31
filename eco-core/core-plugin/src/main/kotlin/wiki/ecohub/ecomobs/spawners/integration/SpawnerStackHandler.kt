package wiki.ecohub.ecomobs.spawners.integration

import wiki.ecohub.ecomobs.spawners.service.SpawnerContext
import wiki.ecohub.ecomobs.spawners.service.SpawnerStacks
import wiki.ecohub.ecomobs.spawners.service.spawner
import org.bukkit.GameMode
import org.bukkit.Material
import org.bukkit.block.CreatureSpawner
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.block.BlockPlaceEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack
import wiki.ecohub.game.item.fast

/**
 * In `consume`: Capped, as a listener on EcoMobSpawnerStackEvent can raise the amount taken
 * above what the player is actually holding.
 *
 * `tryAdd`: Adds one spawner, or the whole held amount when sneaking.
 */
class SpawnerStackHandler(
    private val context: SpawnerContext,
    private val stacks: SpawnerStacks
) : Listener {

    /**
     * Right-clicking a spawner while holding a matching one adds to its stack.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun handleInteract(event: PlayerInteractEvent) {
        val block = event.clickedBlock?.takeIf {
            event.action == Action.RIGHT_CLICK_BLOCK && event.hand == EquipmentSlot.HAND && it.type == Material.SPAWNER
        }
        val state = block?.state as? CreatureSpawner
        val held = event.item
        val taken = if (state != null && held != null) tryAdd(event.player, state, held) else 0

        if (taken > 0) {
            event.isCancelled = true
            consume(event.player, EquipmentSlot.HAND, taken)
        }
    }

    /**
     * Placing a spawner against a matching one adds to its stack instead of placing.
     *
     * The interact handler above normally gets there first; this covers the case where
     * something else lets the interaction through to a real placement.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun handlePlace(event: BlockPlaceEvent) {
        val against = event.blockAgainst
        val state = (if (against.type == Material.SPAWNER) against.state else null) as? CreatureSpawner ?: return

        val taken = tryAdd(event.player, state, event.itemInHand)

        if (taken > 0) {
            event.isCancelled = true
            consume(event.player, event.hand, taken)
        }
    }

    private fun tryAdd(player: Player, state: CreatureSpawner, held: ItemStack): Int {
        val item = if (context.stackSettings.enabled && held.type == Material.SPAWNER) held.clone().fast() else null
        val amount = if (player.isSneaking) held.amount else 1

        return if (item != null && item.spawner.isCustomSpawner) stacks.add(state, item, amount, player) else 0
    }

    private fun consume(player: Player, slot: EquipmentSlot, amount: Int) {
        if (player.gameMode == GameMode.CREATIVE) {
            return
        }

        val item = player.inventory.getItem(slot)

        if (item.type != Material.SPAWNER) {
            return
        }

        item.amount -= amount.coerceAtMost(item.amount)

        player.inventory.setItem(slot, item.takeIf { it.amount > 0 })
    }
}
