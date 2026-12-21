package com.willfp.ecomobs.handler

import com.destroystokyo.paper.event.block.BlockDestroyEvent
import com.willfp.ecomobs.plugin
import com.willfp.ecomobs.spawner.SpawnerHolograms
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.block.Block
import org.bukkit.block.BlockFace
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
import org.bukkit.event.block.FluidLevelChangeEvent
import org.bukkit.event.block.LeavesDecayEvent
import org.bukkit.event.block.SpongeAbsorbEvent
import org.bukkit.event.entity.EntityChangeBlockEvent
import org.bukkit.event.entity.EntityExplodeEvent
import org.bukkit.event.player.PlayerBucketEmptyEvent
import org.bukkit.event.player.PlayerBucketFillEvent
import org.bukkit.event.world.StructureGrowEvent

/**
 * Moves spawner holograms when the blocks against a column's ends change.
 *
 * A column's hologram sits below it when a block covers its top and there is room for the
 * text under its bottom, so a block appearing or disappearing directly on top of a column,
 * or anywhere under it through open air, can move it. Spawners themselves are handled by
 * [SpawnerHandler]; this covers the usual ways other blocks change. Blocks that break
 * when they lose their support are caught by [PaperSpawnerHologramSupportHandler] or
 * [SpigotSpawnerHologramSupportHandler].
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

    /**
     * The exploding block is included: a bed or respawn anchor is already gone when the
     * event fires, so it isn't in the block list.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleBlockExplosion(event: BlockExplodeEvent) {
        refreshAround(event.blockList().map { it.location } + event.block.location)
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

    /**
     * Fluid levelling off and draining away, which [BlockFromToEvent] doesn't cover.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleFluidLevelChange(event: FluidLevelChangeEvent) {
        refreshAround(event.block.location)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleSpongeAbsorb(event: SpongeAbsorbEvent) {
        refreshAround(event.blocks.map { it.location })
    }

    /**
     * Trees and other structures growing from saplings, fungi and bone meal.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleStructureGrow(event: StructureGrowEvent) {
        refreshAround(event.blocks.map { it.location })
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

    internal fun positionsChangedByPiston(piston: Block, moved: List<Block>): List<Location> {
        val facing = (piston.blockData as? Directional)?.facing ?: return emptyList()

        val affected = mutableSetOf(piston.getRelative(facing).location)

        for (block in moved) {
            affected += block.location
            affected += block.getRelative(facing).location
            affected += block.getRelative(facing.oppositeFace).location
        }

        return affected.toList()
    }

    internal fun refreshAround(locations: Collection<Location>) {
        for (location in locations) {
            refreshAround(location)
        }
    }

    internal fun refreshAround(location: Location) {
        if (!SpawnerHolograms.isAgainstColumn(location)) {
            return
        }

        plugin.scheduler.at(location).run {
            SpawnerHolograms.refreshAround(location)
        }
    }
}

/**
 * Catches blocks that break when what holds them up goes, like a wall torch whose wall is
 * mined. Those breaks fire no [BlockBreakEvent], but Paper reports them all through
 * [BlockDestroyEvent].
 *
 * Only registered on Paper: the event class doesn't exist on Spigot.
 */
object PaperSpawnerHologramSupportHandler : Listener {
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleDestroy(event: BlockDestroyEvent) {
        SpawnerHologramHandler.refreshAround(event.block.location)
    }
}

/**
 * The Spigot stand-in for [PaperSpawnerHologramSupportHandler]. Spigot has no event for a
 * block breaking because it lost its support, but such a block can only be held up by one
 * of its six neighbours, and it drops in the same tick that neighbour goes. So whenever a
 * block is removed, the spaces around it are checked too, once the change has happened.
 */
object SpigotSpawnerHologramSupportHandler : Listener {
    private val neighbours = listOf(
        BlockFace.UP,
        BlockFace.DOWN,
        BlockFace.NORTH,
        BlockFace.SOUTH,
        BlockFace.EAST,
        BlockFace.WEST
    )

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
    fun handleEntityChangeBlock(event: EntityChangeBlockEvent) {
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
    fun handleLeavesDecay(event: LeavesDecayEvent) {
        refreshSupported(listOf(event.block))
    }

    private fun refreshSupported(removed: Collection<Block>) {
        val supported = removed.flatMap { block ->
            neighbours.map { block.getRelative(it).location }
        }

        SpawnerHologramHandler.refreshAround(supported.toSet())
    }
}
