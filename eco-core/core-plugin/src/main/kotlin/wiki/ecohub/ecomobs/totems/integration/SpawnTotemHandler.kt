package wiki.ecohub.ecomobs.totems.integration

import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.ecomobs.mobs.service.MobService
import wiki.ecohub.ecomobs.core.event.EventDispatcher
import wiki.ecohub.ecomobs.api.mob.SpawnTotem
import wiki.ecohub.ecomobs.api.mob.SpawnReason
import wiki.ecohub.ecomobs.api.event.EcoMobTotemBuildEvent
import wiki.ecohub.ecomobs.mobs.service.EcoMob
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockPlaceEvent
import wiki.ecohub.game.entity.toDispatcher
import wiki.ecohub.rules.trigger.TriggerData

/** Spawns a mob when a player finishes building its totem. */
class SpawnTotemHandler(
    private val plugin: EcoPlugin,
    private val mobs: MobService,
    private val events: EventDispatcher
) : Listener {
    @EventHandler(ignoreCancelled = true)
    fun handle(event: BlockPlaceEvent) {
        val block = event.block
        val blockBelow = block.getRelative(0, -1, 0)
        val blockTwoBelow = block.getRelative(0, -2, 0)
        val blockAbove = block.getRelative(0, 1, 0)
        val blockTwoAbove = block.getRelative(0, 2, 0)

        val player = event.player
        val location = block.location.add(0.0, 1.5, 0.0)

        val totemPositions = listOf(
            listOf(block, blockBelow, blockTwoBelow),
            listOf(blockTwoAbove, blockAbove, block),
            listOf(blockAbove, block, blockBelow)
        )

        for (totemBlocks in totemPositions) {
            val (top, middle, bottom) = totemBlocks
            val totem = SpawnTotem(top = top.type, middle = middle.type, bottom = bottom.type)

            if (mobs.getMobs().any { it.spawnFromTotem(totem, location, player) }) {
                plugin.scheduler.atLocation(block.location).run {
                    totemBlocks.forEach { it.type = Material.AIR }
                }

                return
            }
        }
    }

    private fun EcoMob.spawnFromTotem(totem: SpawnTotem, location: Location, player: Player): Boolean {
        val isBuildable = this.totemOptions?.let { options ->
            options.totem == totem && options.conditions.areMetAndTrigger(
                TriggerData(
                    player = player
                ).dispatch(player.toDispatcher())
            )
        } == true

        if (!isBuildable) {
            return false
        }

        val buildEvent = EcoMobTotemBuildEvent(this, totem, location, player)

        return events.dispatch(buildEvent) && this.spawn(buildEvent.location, SpawnReason.TOTEM) != null
    }
}
