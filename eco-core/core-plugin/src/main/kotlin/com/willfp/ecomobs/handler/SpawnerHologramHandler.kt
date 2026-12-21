package com.willfp.ecomobs.handler

import com.willfp.ecomobs.plugin
import com.willfp.ecomobs.spawner.SpawnerHolograms
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.block.Block
import org.bukkit.block.data.Directional
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.block.BlockBurnEvent
import org.bukkit.event.block.BlockExplodeEvent
import org.bukkit.event.block.BlockFadeEvent
import org.bukkit.event.block.BlockFormEvent
import org.bukkit.event.block.BlockFromToEvent
import org.bukkit.event.block.BlockMultiPlaceEvent
import org.bukkit.event.block.BlockPistonExtendEvent
import org.bukkit.event.block.BlockPistonRetractEvent
import org.bukkit.event.block.BlockPlaceEvent
import org.bukkit.event.block.BlockSpreadEvent
import org.bukkit.event.block.LeavesDecayEvent
import org.bukkit.event.entity.EntityChangeBlockEvent
import org.bukkit.event.entity.EntityExplodeEvent
import org.bukkit.event.player.PlayerBucketEmptyEvent
import org.bukkit.event.player.PlayerBucketFillEvent

/**
 * Moves spawner holograms when the blocks against a column's ends change.
 *
 * A column's hologram sits below it when a block covers its top and the space under its
 * bottom is empty, so any block appearing or disappearing directly above or below a
 * column can move it. Spawners themselves are handled by [SpawnerHandler]; this covers
 * every other block.
 *
 * A piston changes every position a moved block leaves or enters, plus the piston head
 * in front of it. Blocks move along the piston's facing, one way on extend and the other
 * on retract, so both neighbours along it are taken.
 *
 * Every one of these events fires before the world changes, so the rebuild is deferred
 * until the block is actually there (or gone). Anything missed here is put right the
 * next time the chunk loads or the plugin reloads.
 */
object SpawnerHologramHandler : Listener {

    /**
     * Skips spawners: a placed spawner joins or starts a column, and [SpawnerHandler]
     * rebuilds that.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handlePlace(event: BlockPlaceEvent) {
        if (event.block.type == Material.SPAWNER) {
            return
        }

        if (event is BlockMultiPlaceEvent) {
            refreshAround(event.replacedBlockStates.map { it.location })
        } else {
            refreshAround(event.block.location)
        }
    }

    /**
     * Spawners included: [SpawnerHandler] rebuilds the broken spawner's own column
     * while the block is still standing, which a column above or below it would read
     * as covered.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleBreak(event: BlockBreakEvent) {
        refreshAround(event.block.location)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleEntityExplosion(event: EntityExplodeEvent) {
        refreshAround(event.blockList().map { it.location })
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleBlockExplosion(event: BlockExplodeEvent) {
        refreshAround(event.blockList().map { it.location })
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handlePistonExtend(event: BlockPistonExtendEvent) {
        refreshAround(positionsChangedByPiston(event.block, event.blocks))
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handlePistonRetract(event: BlockPistonRetractEvent) {
        refreshAround(positionsChangedByPiston(event.block, event.blocks))
    }

    /**
     * Falling blocks landing or lifting off, endermen, and the like.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleEntityChangeBlock(event: EntityChangeBlockEvent) {
        refreshAround(event.block.location)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleFlow(event: BlockFromToEvent) {
        refreshAround(event.toBlock.location)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleBucketEmpty(event: PlayerBucketEmptyEvent) {
        refreshAround(event.block.location)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleBucketFill(event: PlayerBucketFillEvent) {
        refreshAround(event.block.location)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleForm(event: BlockFormEvent) {
        refreshAround(event.block.location)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleFade(event: BlockFadeEvent) {
        refreshAround(event.block.location)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleSpread(event: BlockSpreadEvent) {
        refreshAround(event.block.location)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleBurn(event: BlockBurnEvent) {
        refreshAround(event.block.location)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleLeavesDecay(event: LeavesDecayEvent) {
        refreshAround(event.block.location)
    }

    private fun positionsChangedByPiston(piston: Block, moved: List<Block>): List<Location> {
        val facing = (piston.blockData as? Directional)?.facing ?: return emptyList()

        val affected = mutableSetOf(piston.getRelative(facing).location)

        for (block in moved) {
            affected += block.location
            affected += block.getRelative(facing).location
            affected += block.getRelative(facing.oppositeFace).location
        }

        return affected.toList()
    }

    private fun refreshAround(locations: Collection<Location>) {
        for (location in locations) {
            refreshAround(location)
        }
    }

    private fun refreshAround(location: Location) {
        if (!SpawnerHolograms.isAgainstColumn(location)) {
            return
        }

        plugin.scheduler.at(location).run {
            SpawnerHolograms.refreshAround(location)
        }
    }
}
