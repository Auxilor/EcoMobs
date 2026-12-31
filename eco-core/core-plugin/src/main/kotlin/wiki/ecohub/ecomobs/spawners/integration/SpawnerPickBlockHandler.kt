package wiki.ecohub.ecomobs.spawners.integration

import wiki.ecohub.ecomobs.api.event.EcoMobSpawnerPickBlockEvent
import wiki.ecohub.ecomobs.core.event.EventDispatcher
import wiki.ecohub.ecomobs.spawners.service.SpawnerContext
import wiki.ecohub.ecomobs.spawners.service.spawner
import wiki.ecohub.ecomobs.spawners.service.toReplicaSpawnerItem
import io.papermc.paper.event.player.PlayerPickItemEvent
import org.bukkit.GameMode
import org.bukkit.Material
import org.bukkit.block.CreatureSpawner
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryCreativeEvent
import org.bukkit.inventory.ItemStack
import wiki.ecohub.game.item.fast
import wiki.ecohub.ui.display.Display

/**
 * What picking the spawner [player] is looking at gives them.
 *
 * A vanilla spawner gives back a replica of itself rather than the empty block vanilla
 * would hand over, so what you pick up is what you were looking at - and stacks like
 * the spawners EcoMobs gives out.
 *
 * Null when there is nothing for EcoMobs to do. [PickResult.cancelled] is true when a
 * plugin cancelled the pick, in which case the pick shouldn't happen at all.
 */
internal fun pickSpawner(player: Player, events: EventDispatcher): PickResult? {
    val target = player.takeIf { it.gameMode == GameMode.CREATIVE }
        ?.getTargetBlockExact(5)
        ?.takeIf { it.type == Material.SPAWNER }
    val state = target?.state as? CreatureSpawner ?: return null

    val item = state.toReplicaSpawnerItem()

    val pickEvent = EcoMobSpawnerPickBlockEvent(player, target.location, state.spawner.mob, item)
    events.dispatch(pickEvent)

    if (!pickEvent.isCancelled) {
        Display.render(item, player)
    }

    return PickResult(item, cancelled = pickEvent.isCancelled)
}

internal class PickResult(val item: ItemStack, val cancelled: Boolean)

/**
 * Creative pick-block on Paper 1.21.4+, which has an event for it.
 *
 * Only registered on Paper: the event class doesn't exist on Spigot.
 */
class PaperSpawnerPickBlockHandler(
    private val context: SpawnerContext
) : Listener {
    @EventHandler(ignoreCancelled = true)
    fun handle(event: PlayerPickItemEvent) {
        val player = event.player
        val result = pickSpawner(player, context.events) ?: return

        if (result.cancelled) {
            event.isCancelled = true
            return
        }

        context.plugin.scheduler.onEntity(player).run {
            player.inventory.setItem(player.inventory.heldItemSlot, result.item)
        }
    }
}

/**
 * Creative pick-block on Spigot, and on Paper before 1.21.4, which have no event for it.
 *
 * A creative client does its own pick-block and tells the server which item to put in
 * the slot, which arrives as an [InventoryCreativeEvent] carrying a plain spawner. That
 * item is swapped for the replica while the player is looking at a spawner.
 *
 * The server can't tell that apart from taking a blank spawner out of the creative menu
 * while looking at one, so that gives the replica too.
 */
class SpigotSpawnerPickBlockHandler(
    private val context: SpawnerContext
) : Listener {
    /**
     * Already carrying EcoMobs data, so it is an EcoMobs spawner item, not a pick.
     */
    @EventHandler(ignoreCancelled = true)
    fun handle(event: InventoryCreativeEvent) {
        val player = event.whoClicked as? Player ?: return
        val cursor = event.cursor
        val result = if (cursor.type == Material.SPAWNER && !cursor.fast().spawner.isCustomSpawner) {
            pickSpawner(player, context.events)
        } else {
            null
        }

        if (result?.cancelled == true) {
            event.isCancelled = true
        } else if (result != null) {
            event.setCursor(result.item)
        }
    }
}
