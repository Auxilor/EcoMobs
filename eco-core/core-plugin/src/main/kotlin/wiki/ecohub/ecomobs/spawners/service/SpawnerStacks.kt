package wiki.ecohub.ecomobs.spawners.service

import wiki.ecohub.ecomobs.api.event.EcoMobSpawnerStackEvent
import wiki.ecohub.ecomobs.spawners.ui.SpawnerHolograms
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
     *
     * Capped again, as a listener is free to raise the amount past what fits.
     *
     * Stacking onto a natural spawner makes it the player's own: it stops dropping
     * natural spawner XP, and its mobs stack like any placed spawner's.
     */
    fun add(state: CreatureSpawner, item: FastItemStack, amount: Int, player: Player? = null): Int {
        val bothCustom = state.spawner.isCustomSpawner && item.spawner.isCustomSpawner
        val canStack = context.stackSettings.isEnabledFor(state.spawner.mob) && bothCustom &&
            state.spawner.matches(item.spawner, context.settings.vanilla)
        val current = state.spawner.stackSize
        val space = context.stackSettings.maxSizeFor(state.spawner.mob) - current

        if (!canStack || space <= 0 || amount <= 0) {
            return 0
        }

        val stackEvent = EcoMobSpawnerStackEvent(
            location = state.location,
            mobId = state.spawner.mob,
            player = player,
            currentSize = current,
            amount = minOf(a = amount, b = space)
        )

        val taken = if (context.events.dispatch(stackEvent)) {
            stackEvent.amount.coerceIn(minimumValue = 0, maximumValue = space)
        } else {
            0
        }

        if (taken > 0) {
            state.spawner.stackSize = current + taken
            state.spawner.isPlaced = true
            state.update()

            placed.sync(state)

            holograms.refresh(state.location)
        }

        return taken
    }
}
