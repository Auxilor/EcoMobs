package com.willfp.ecomobs.spawners.service

import com.willfp.ecomobs.api.event.EcoMobSpawnerStackEvent
import com.willfp.ecomobs.spawners.ui.SpawnerHolograms
import org.bukkit.block.CreatureSpawner
import org.bukkit.entity.Player
import wiki.ecohub.game.item.FastItemStack

/** Stacks spawners onto each other. */
class SpawnerStacks(
    private val context: SpawnerContext,
    private val placed: PlacedSpawners,
    private val holograms: SpawnerHolograms
) {
    /**
     * Adds up to [amount] spawners from [item] onto the stack at [state], returning how
     * many were actually taken. Zero means the two don't match, or the stack is full.
     *
     * [player] is whoever is stacking them, and is only carried through to
     * [EcoMobSpawnerStackEvent].
     */
    fun add(state: CreatureSpawner, item: FastItemStack, amount: Int, player: Player? = null): Int {
        if (!context.stackSettings.enabled) {
            return 0
        }

        if (!state.spawner.isCustomSpawner || !item.spawner.isCustomSpawner) {
            return 0
        }

        if (!state.spawner.matches(item.spawner, context.settings.vanilla)) {
            return 0
        }

        val current = state.spawner.stackSize
        val space = context.stackSettings.maxSize - current

        if (space <= 0 || amount <= 0) {
            return 0
        }

        val stackEvent = EcoMobSpawnerStackEvent(
            state.location,
            state.spawner.mob,
            player,
            current,
            minOf(amount, space)
        )

        if (!context.events.dispatch(stackEvent)) {
            return 0
        }

        // Capped again, as a listener is free to raise the amount past what fits.
        val taken = stackEvent.amount.coerceIn(0, space)

        if (taken <= 0) {
            return 0
        }

        state.spawner.stackSize = current + taken
        state.update()

        placed.sync(state)

        holograms.refresh(state.location)

        return taken
    }
}
