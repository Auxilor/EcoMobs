package wiki.ecohub.ecomobs.spawners.integration

import wiki.ecohub.ecomobs.api.event.EcoMobSpawnerBreakEvent
import wiki.ecohub.ecomobs.api.event.EcoMobSpawnerPlaceEvent
import wiki.ecohub.ecomobs.api.event.EcoMobSpawnerUnstackEvent
import wiki.ecohub.ecomobs.spawners.service.PlacedSpawners
import wiki.ecohub.ecomobs.spawners.service.SpawnerContext
import wiki.ecohub.ecomobs.spawners.service.SpawnerSpawning
import wiki.ecohub.ecomobs.spawners.service.applyVanillaSettings
import wiki.ecohub.ecomobs.spawners.service.isNaturalSpawner
import wiki.ecohub.ecomobs.spawners.service.isVanillaSpawner
import wiki.ecohub.ecomobs.spawners.service.spawner
import wiki.ecohub.ecomobs.spawners.service.toPlacedSpawner
import wiki.ecohub.ecomobs.spawners.service.toSpawnerItem
import wiki.ecohub.ecomobs.spawners.ui.SpawnerHolograms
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
import org.bukkit.inventory.ItemStack
import wiki.ecohub.game.item.FastItemStack
import wiki.ecohub.game.item.fast

/**
 * `consumeExtra`: Takes the [extra] spawner items beyond the one vanilla removes for the placement.
 *
 * Deferred a tick, as a later handler (stacking onto the spawner placed against) can
 * still cancel the placement, in which case nothing extra is taken.
 *
 * `resolvePickup`: Whether breaking the spawner gives an item back, or null if the player cannot
 * break it, in which case they have already been told why.
 */
class SpawnerHandler(
    private val context: SpawnerContext,
    private val placedSpawners: PlacedSpawners,
    private val holograms: SpawnerHolograms,
    private val spawning: SpawnerSpawning
) : Listener {

    /**
     * A snapshot, as the placed item is gone by the time the block state exists.
     *
     * A vanilla spawner still needs tracking, as EcoMobs ticks every spawner.
     *
     * Sneaking places the whole held stack at once, mirroring sneak-break taking it all.
     */
    @EventHandler(ignoreCancelled = true)
    fun handlePlace(event: BlockPlaceEvent) {
        val placed = event.itemInHand.clone().fast()
        val location = event.block.location
        val mobId = placed.spawner.mob

        if (!placed.spawner.isCustomSpawner) {
            context.plugin.scheduler.atLocation(location).run {
                (location.block.state as? CreatureSpawner)?.let { state ->
                    state.spawner.isPlaced = true
                    state.update()

                    placedSpawners.sync(state)
                    holograms.refresh(location)
                }
            }
        } else if (mobId != null) {
            placeCustom(event, placed, mobId)
        }
    }

    private fun placeCustom(event: BlockPlaceEvent, placed: FastItemStack, mobId: String) {
        val location = event.block.location
        val perItem = placed.spawner.stackSize.coerceAtLeast(1)

        val extraItems = if (context.stackSettings.isEnabledFor(mobId) && event.player.isSneaking) {
            val maxExtra = (context.stackSettings.maxSizeFor(mobId) / perItem - 1).coerceAtLeast(0)
            (event.itemInHand.amount - 1).coerceIn(minimumValue = 0, maximumValue = maxExtra)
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

        context.plugin.scheduler.atLocation(location).run {
            (location.block.state as? CreatureSpawner)?.let { state ->
                placed.spawner.copyTo(state.spawner)
                state.spawner.isPlaced = true
                state.spawner.stackSize = stackSize
                state.applyVanillaSettings(context.settings.vanilla)
                val spawnedType = spawning.resolveEntityType(mobId)
                if (spawnedType != null) {
                    state.spawnedType = spawnedType
                }
                state.update()

                placedSpawners.sync(state)
                holograms.refresh(location)
            }
        }

        if (extraItems > 0) {
            consumeExtra(event, extraItems)
        }
    }

    private fun consumeExtra(event: BlockPlaceEvent, extra: Int) {
        val player = event.player

        if (player.gameMode != GameMode.CREATIVE) {
            context.plugin.scheduler.onEntity(player).run {
                val item = player.inventory.getItem(event.hand)

                if (!event.isCancelled && item.type == Material.SPAWNER) {
                    item.amount -= extra.coerceAtMost(item.amount)

                    player.inventory.setItem(event.hand, item.takeIf { it.amount > 0 })
                }
            }
        }
    }

    /**
     * Trial spawners are their own block with their own rules, and EcoMobs has
     * nothing to do with them.
     *
     * Spawners that never fired a place event (/setblock, world edits, pastes) are
     * otherwise only picked up on chunk load, so register them the first time they tick.
     *
     * EcoMobs runs the loop for every spawner, so vanilla's attempt is dropped.
     */
    @EventHandler(ignoreCancelled = true)
    fun handleSpawn(event: SpawnerSpawnEvent) {
        val state = event.spawner ?: return

        if (state.block.type != Material.SPAWNER) {
            return
        }

        val spawnerLocation = state.location

        val added = placedSpawners.setIfAbsent(
            spawnerLocation,
            state.toPlacedSpawner()
        )

        if (added) {
            holograms.refresh(spawnerLocation)
        }

        event.isCancelled = true
    }

    /**
     * Null means the player cannot break it at all, and has been told why.
     *
     * A stacked spawner gives up one spawner per break, or the whole stack on sneak.
     *
     * The block stays put on this path, so the stack always keeps at least one.
     */
    @EventHandler(ignoreCancelled = true)
    fun handleBreak(event: BlockBreakEvent) {
        val block = event.block
        val state = (if (block.type == Material.SPAWNER) block.state else null) as? CreatureSpawner ?: return
        val natural = state.isNaturalSpawner

        if (!state.spawner.isCustomSpawner) {
            placedSpawners.remove(block.location)
            holograms.refresh(block.location)
        } else {
            val dropsItem = resolvePickup(event.player, state)

            when {
                dropsItem == null -> {
                    event.isCancelled = true
                }

                context.stackSettings.isEnabledFor(state.spawner.mob) && state.spawner.stackSize > 1 &&
                    !event.player.isSneaking -> {
                    unstackOne(event, state, dropsItem, natural)
                }

                else -> {
                    breakWhole(event, state, dropsItem, natural)
                }
            }
        }
    }

    private fun unstackOne(event: BlockBreakEvent, state: CreatureSpawner, dropsItem: Boolean, natural: Boolean) {
        val block = event.block
        val stackSize = state.spawner.stackSize
        event.isCancelled = true

        val unstackEvent = EcoMobSpawnerUnstackEvent(
            player = event.player,
            location = block.location,
            mobId = state.spawner.mob,
            currentSize = stackSize,
            amount = 1,
            dropsItem = dropsItem
        )

        context.events.dispatch(unstackEvent)

        if (!unstackEvent.isCancelled) {
            val taken = unstackEvent.amount.coerceIn(minimumValue = 1, maximumValue = stackSize - 1)

            state.spawner.stackSize = stackSize - taken
            state.update()

            placedSpawners.sync(state)

            if (unstackEvent.dropsItem) {
                block.world.dropItemNaturally(block.location, minedSpawnerItem(state, natural, taken))
            }

            holograms.refresh(block.location)
        }
    }

    private fun breakWhole(event: BlockBreakEvent, state: CreatureSpawner, dropsItem: Boolean, natural: Boolean) {
        val block = event.block
        val breakEvent = EcoMobSpawnerBreakEvent(
            event.player,
            block.location,
            state.spawner.mob,
            state.spawner.stackSize,
            dropsItem
        )

        context.events.dispatch(breakEvent)

        if (breakEvent.isCancelled) {
            event.isCancelled = true
        } else {
            if (breakEvent.dropsItem) {
                event.isDropItems = false
                block.world.dropItemNaturally(
                    block.location,
                    minedSpawnerItem(state, natural, state.spawner.stackSize)
                )
            }

            placedSpawners.remove(block.location)
            holograms.refresh(block.location)
        }
    }

    /**
     * Stops a vanilla spawner a player has placed dropping XP, as placing and mining one
     * over and over would otherwise be an XP farm. EcoMobs' own spawners and natural
     * ones drop XP as vanilla would.
     */
    @EventHandler(ignoreCancelled = true)
    fun handlePlacedSpawnerXp(event: BlockBreakEvent) {
        val state = if (event.block.type == Material.SPAWNER && !context.settings.vanilla.placedXp) {
            event.block.state as? CreatureSpawner
        } else {
            null
        }

        if (state != null && state.isVanillaSpawner && !state.isNaturalSpawner) {
            event.expToDrop = 0
        }
    }

    private fun minedSpawnerItem(state: CreatureSpawner, natural: Boolean, amount: Int): ItemStack {
        val item = state.toSpawnerItem(amount)

        if (!natural || !context.settings.vanilla.noAIWhenMined) {
            return item
        }

        val fastItem = item.fast()
        fastItem.spawner.noAI = true
        return fastItem.unwrap()
    }

    private fun resolvePickup(player: Player, state: CreatureSpawner): Boolean? =
        when (state.spawner.resolve(context.settings.vanilla).pickup) {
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
                    player.inventory.itemInMainHand.itemMeta
                        ?.run { enchants.containsKey(Enchantment.SILK_TOUCH) } == true
                }
            }

            else -> {
                false
            }
        }
}
