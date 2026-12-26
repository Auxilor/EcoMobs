package wiki.ecohub.ecomobs.spawners.integration

import wiki.ecohub.ecomobs.spawners.ui.SpawnerHolograms
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBurnEvent
import org.bukkit.event.block.BlockFadeEvent
import org.bukkit.event.block.BlockFormEvent
import org.bukkit.event.block.BlockFromToEvent
import org.bukkit.event.block.BlockSpreadEvent
import org.bukkit.event.block.FluidLevelChangeEvent
import org.bukkit.event.block.LeavesDecayEvent
import org.bukkit.event.block.SpongeAbsorbEvent
import org.bukkit.event.world.StructureGrowEvent

/** Moves spawner holograms when blocks around a column flow, grow, burn or fade. */
class HologramNatureHandler(
    private val holograms: SpawnerHolograms
) : Listener {
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleFlow(event: BlockFromToEvent) {
        holograms.refreshAround(event.toBlock.location)
    }

    /** Fluid draining away, which [BlockFromToEvent] does not cover. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleFluidLevelChange(event: FluidLevelChangeEvent) {
        holograms.refreshAround(event.block.location)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleSponge(event: SpongeAbsorbEvent) {
        event.blocks.forEach { holograms.refreshAround(it.location) }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleGrow(event: StructureGrowEvent) {
        event.blocks.forEach { holograms.refreshAround(it.location) }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleForm(event: BlockFormEvent) {
        holograms.refreshAround(event.block.location)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleSpread(event: BlockSpreadEvent) {
        holograms.refreshAround(event.block.location)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleFade(event: BlockFadeEvent) {
        holograms.refreshAround(event.block.location)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleBurn(event: BlockBurnEvent) {
        holograms.refreshAround(event.block.location)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleDecay(event: LeavesDecayEvent) {
        holograms.refreshAround(event.block.location)
    }
}
