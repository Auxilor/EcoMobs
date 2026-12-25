package wiki.ecohub.ecomobs.spawners.integration

import com.destroystokyo.paper.event.block.BlockDestroyEvent
import wiki.ecohub.ecomobs.spawners.ui.SpawnerHolograms
import org.bukkit.block.Block
import org.bukkit.block.BlockFace
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.block.BlockBurnEvent
import org.bukkit.event.block.BlockExplodeEvent
import org.bukkit.event.block.BlockFadeEvent
import org.bukkit.event.block.BlockPistonExtendEvent
import org.bukkit.event.block.BlockPistonRetractEvent
import org.bukkit.event.block.LeavesDecayEvent
import org.bukkit.event.entity.EntityChangeBlockEvent
import org.bukkit.event.entity.EntityExplodeEvent

/**
 * Moves spawner holograms when a block breaks because it lost its support, like a wall torch whose
 * wall is mined.
 *
 * Only registered on Paper: the event class doesn't exist on Spigot.
 */
class PaperHologramSupportHandler(
    private val holograms: SpawnerHolograms
) : Listener {
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleDestroy(event: BlockDestroyEvent) {
        holograms.refreshAround(event.block.location)
    }
}

private val neighbours = listOf(
    BlockFace.UP,
    BlockFace.DOWN,
    BlockFace.NORTH,
    BlockFace.SOUTH,
    BlockFace.EAST,
    BlockFace.WEST
)

/**
 * The Spigot version of [PaperHologramSupportHandler]. Spigot has no event for a block that lost its
 * support, but only one of the six neighbours can hold it up. So the spaces around every removed
 * block are checked too.
 */
class SpigotHologramSupportHandler(
    private val holograms: SpawnerHolograms
) : Listener {
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleBreak(event: BlockBreakEvent) {
        refreshSupported(listOf(event.block))
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleEntityExplosion(event: EntityExplodeEvent) {
        refreshSupported(event.blockList())
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleBlockExplosion(event: BlockExplodeEvent) {
        refreshSupported(event.blockList() + event.block)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handlePistonExtend(event: BlockPistonExtendEvent) {
        refreshSupported(event.blocks)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handlePistonRetract(event: BlockPistonRetractEvent) {
        refreshSupported(event.blocks)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleEntityChange(event: EntityChangeBlockEvent) {
        refreshSupported(listOf(event.block))
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleFade(event: BlockFadeEvent) {
        refreshSupported(listOf(event.block))
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleBurn(event: BlockBurnEvent) {
        refreshSupported(listOf(event.block))
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleDecay(event: LeavesDecayEvent) {
        refreshSupported(listOf(event.block))
    }

    private fun refreshSupported(removed: Collection<Block>) {
        removed.flatMap { block -> neighbours.map { block.getRelative(it) } }
            .toSet()
            .forEach { holograms.refreshAround(it.location) }
    }
}
