package wiki.ecohub.ecomobs.spawners.integration

import wiki.ecohub.ecomobs.spawners.ui.SpawnerHolograms
import org.bukkit.Material
import org.bukkit.block.Block
import org.bukkit.block.data.Directional
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.block.BlockExplodeEvent
import org.bukkit.event.block.BlockMultiPlaceEvent
import org.bukkit.event.block.BlockPistonExtendEvent
import org.bukkit.event.block.BlockPistonRetractEvent
import org.bukkit.event.block.BlockPlaceEvent
import org.bukkit.event.entity.EntityChangeBlockEvent
import org.bukkit.event.entity.EntityExplodeEvent
import org.bukkit.event.player.PlayerBucketEmptyEvent
import org.bukkit.event.player.PlayerBucketFillEvent

/**
 * Moves spawner holograms when players, explosions, pistons or mobs change the blocks around a
 * column. Anything missed is put right when the chunk loads or the plugin reloads.
 */
class HologramBlockHandler(
    private val holograms: SpawnerHolograms
) : Listener {
    /** Skips spawners: [SpawnerHandler] rebuilds the column that a placed spawner joins or starts. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handlePlace(event: BlockPlaceEvent) {
        if (event.block.type == Material.SPAWNER) {
            return
        }

        if (event is BlockMultiPlaceEvent) {
            event.replacedBlockStates.forEach { holograms.refreshAround(it.location) }
        } else {
            holograms.refreshAround(event.block.location)
        }
    }

    /** Includes spawners, as [SpawnerHandler] rebuilds only their own column, while the block still stands. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleBreak(event: BlockBreakEvent) {
        holograms.refreshAround(event.block.location)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleEntityExplosion(event: EntityExplodeEvent) {
        event.blockList().forEach { holograms.refreshAround(it.location) }
    }

    /** Includes the exploding block: a bed or respawn anchor is not in the block list. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleBlockExplosion(event: BlockExplodeEvent) {
        (event.blockList() + event.block).forEach { holograms.refreshAround(it.location) }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handlePistonExtend(event: BlockPistonExtendEvent) {
        event.block.pistonPathsAndHead(event.blocks).forEach { holograms.refreshAround(it.location) }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handlePistonRetract(event: BlockPistonRetractEvent) {
        event.block.pistonPathsAndHead(event.blocks).forEach { holograms.refreshAround(it.location) }
    }

    /** Falling blocks, endermen, and the like. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleEntityChange(event: EntityChangeBlockEvent) {
        holograms.refreshAround(event.block.location)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleBucketEmpty(event: PlayerBucketEmptyEvent) {
        holograms.refreshAround(event.block.location)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleBucketFill(event: PlayerBucketFillEvent) {
        holograms.refreshAround(event.block.location)
    }

    private fun Block.pistonPathsAndHead(moved: List<Block>): Set<Block> {
        val facing = (blockData as? Directional)?.facing ?: return emptySet()

        return moved.flatMap { listOf(it, it.getRelative(facing), it.getRelative(facing.oppositeFace)) }
            .toSet() + getRelative(facing)
    }
}
