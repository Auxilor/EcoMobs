package com.willfp.ecomobs.spawners.integration

import com.willfp.ecomobs.api.event.EcoMobSpawnerBreakEvent
import com.willfp.ecomobs.api.event.EcoMobSpawnerPlaceEvent
import com.willfp.ecomobs.api.event.EcoMobSpawnerUnstackEvent
import com.willfp.ecomobs.spawners.service.PlacedSpawners
import com.willfp.ecomobs.spawners.service.SpawnerContext
import com.willfp.ecomobs.spawners.service.SpawnerSpawning
import com.willfp.ecomobs.spawners.service.applyVanillaSettings
import com.willfp.ecomobs.spawners.service.spawner
import com.willfp.ecomobs.spawners.service.toPlacedSpawner
import com.willfp.ecomobs.spawners.service.toSpawnerItem
import com.willfp.ecomobs.spawners.ui.SpawnerHolograms
import org.bukkit.GameMode
import org.bukkit.Material
import org.bukkit.block.CreatureSpawner
import org.bukkit.enchantments.Enchantment
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.block.BlockPlaceEvent
import org.bukkit.event.entity.SpawnerSpawnEvent
import wiki.ecohub.game.item.fast

class SpawnerHandler(
    private val context: SpawnerContext,
    private val placedSpawners: PlacedSpawners,
    private val holograms: SpawnerHolograms,
    private val spawning: SpawnerSpawning
) : Listener {

    @EventHandler(ignoreCancelled = true)
    fun handlePlace(event: BlockPlaceEvent) {
        // A snapshot, as the placed item is gone by the time the block state exists.
        val placed = event.itemInHand.clone().fast()
        val location = event.block.location

        if (!placed.spawner.isCustomSpawner) {
            // A vanilla spawner still needs tracking, as EcoMobs ticks every spawner.
            context.plugin.scheduler.at(location).run {
                val state = location.block.state as? CreatureSpawner ?: return@run

                placedSpawners.sync(state)
                holograms.refresh(location)
            }
            return
        }

        val mobId = placed.spawner.mob ?: return

        val perItem = placed.spawner.stackSize.coerceAtLeast(1)

        // Sneaking places the whole held stack at once, mirroring sneak-break taking it all.
        val extraItems = if (context.stackSettings.enabled && event.player.isSneaking) {
            val maxExtra = (context.stackSettings.maxSize / perItem - 1).coerceAtLeast(0)
            (event.itemInHand.amount - 1).coerceIn(0, maxExtra)
        } else {
            0
        }

        val stackSize = perItem * (extraItems + 1)

        val placeEvent = EcoMobSpawnerPlaceEvent(event.player, location, mobId, stackSize)
        context.events.dispatch(placeEvent)

        if (placeEvent.isCancelled) {
            event.isCancelled = true
            return
        }

        context.plugin.scheduler.at(location).run {
            val state = location.block.state as? CreatureSpawner ?: return@run

            placed.spawner.copyTo(state.spawner)
            state.spawner.stackSize = stackSize
            state.applyVanillaSettings(context.settings.vanilla)
            spawning.resolveEntityType(mobId)?.let { state.spawnedType = it }
            state.update()

            placedSpawners.sync(state)
            holograms.refresh(location)
        }

        if (extraItems > 0) {
            consumeExtra(event, extraItems)
        }
    }

    /**
     * Takes the [extra] spawner items beyond the one vanilla removes for the placement.
     *
     * Deferred a tick, as a later handler (stacking onto the spawner placed against) can
     * still cancel the placement, in which case nothing extra is taken.
     */
    private fun consumeExtra(event: BlockPlaceEvent, extra: Int) {
        val player = event.player

        if (player.gameMode == GameMode.CREATIVE) {
            return
        }

        context.plugin.scheduler.on(player).run {
            if (event.isCancelled) {
                return@run
            }

            val item = player.inventory.getItem(event.hand)

            if (item.type != Material.SPAWNER) {
                return@run
            }

            item.amount -= extra.coerceAtMost(item.amount)

            player.inventory.setItem(event.hand, item.takeIf { it.amount > 0 })
        }
    }

    @EventHandler(ignoreCancelled = true)
    fun handleSpawn(event: SpawnerSpawnEvent) {
        val state = event.spawner ?: return

        // Trial spawners are their own block with their own rules, and EcoMobs has
        // nothing to do with them.
        if (state.block.type != Material.SPAWNER) {
            return
        }

        // Spawners that never fired a place event (/setblock, world edits, pastes) are
        // otherwise only picked up on chunk load, so register them the first time they tick.
        val spawnerLocation = state.location

        val added = placedSpawners.setIfAbsent(
            spawnerLocation,
            state.toPlacedSpawner()
        )

        if (added) {
            holograms.refresh(spawnerLocation)
        }

        // EcoMobs runs the loop for every spawner, so vanilla's attempt is dropped.
        event.isCancelled = true
    }

    @EventHandler(ignoreCancelled = true)
    fun handleBreak(event: BlockBreakEvent) {
        val block = event.block
        if (block.type != Material.SPAWNER) return

        val state = block.state as? CreatureSpawner ?: return
        if (!state.spawner.isCustomSpawner) {
            placedSpawners.remove(block.location)
            holograms.refresh(block.location)
            return
        }

        val player = event.player

        // Null means the player cannot break it at all, and has been told why.
        val dropsItem = resolvePickup(player, state) ?: run {
            event.isCancelled = true
            return
        }

        val stackSize = state.spawner.stackSize

        // A stacked spawner gives up one spawner per break, or the whole stack on sneak.
        if (context.stackSettings.enabled && stackSize > 1 && !player.isSneaking) {
            event.isCancelled = true

            val unstackEvent = EcoMobSpawnerUnstackEvent(
                player,
                block.location,
                state.spawner.mob,
                stackSize,
                1,
                dropsItem
            )

            context.events.dispatch(unstackEvent)

            if (unstackEvent.isCancelled) {
                return
            }

            // The block stays put on this path, so the stack always keeps at least one.
            val taken = unstackEvent.amount.coerceIn(1, stackSize - 1)

            state.spawner.stackSize = stackSize - taken
            state.update()

            placedSpawners.sync(state)

            if (unstackEvent.dropsItem) {
                block.world.dropItemNaturally(block.location, state.toSpawnerItem(taken))
            }

            holograms.refresh(block.location)
            return
        }

        val breakEvent = EcoMobSpawnerBreakEvent(
            player,
            block.location,
            state.spawner.mob,
            stackSize,
            dropsItem
        )

        context.events.dispatch(breakEvent)

        if (breakEvent.isCancelled) {
            event.isCancelled = true
            return
        }

        if (breakEvent.dropsItem) {
            event.isDropItems = false
            block.world.dropItemNaturally(block.location, state.toSpawnerItem())
        }

        placedSpawners.remove(block.location)
        holograms.refresh(block.location)
    }

    /**
     * Whether breaking the spawner gives an item back, or null if the player cannot
     * break it, in which case they have already been told why.
     */
    private fun resolvePickup(player: Player, state: CreatureSpawner): Boolean? =
        when (state.spawner.pickup) {
            "allow" -> {
                if (player.hasPermission("ecomobs.spawner.pickup")) {
                    true
                } else {
                    player.sendMessage(context.plugin.langYml.getMessage("spawner-cannot-pickup"))
                    null
                }
            }

            "silk_touch" -> {
                if (!player.hasPermission("ecomobs.spawner.pickup.silktouch")) {
                    player.sendMessage(context.plugin.langYml.getMessage("spawner-cannot-pickup"))
                    null
                } else {
                    player.inventory.itemInMainHand
                        .itemMeta?.enchants?.containsKey(Enchantment.SILK_TOUCH) == true
                }
            }

            else -> false
        }
}
