package wiki.ecohub.ecomobs.stacking.integration

import wiki.ecohub.ecomobs.api.event.EcoMobStackDeathEvent
import wiki.ecohub.ecomobs.api.event.EcoMobStackSplitEvent
import wiki.ecohub.ecomobs.api.mob.SpawnReason
import wiki.ecohub.ecomobs.core.event.EventDispatcher
import wiki.ecohub.ecomobs.mobs.service.MobService
import wiki.ecohub.ecomobs.spawners.service.SpawnerOrigin
import wiki.ecohub.ecomobs.spawners.service.applySpawnerOneHit
import wiki.ecohub.ecomobs.stacking.service.MobStacks
import wiki.ecohub.ecomobs.stacking.service.StackSettings
import wiki.ecohub.ecomobs.stacking.service.stack
import java.util.Random
import org.bukkit.entity.Ageable
import org.bukkit.entity.Mob
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.CreatureSpawnEvent
import org.bukkit.event.entity.EntityDeathEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.loot.LootContext
import org.bukkit.loot.Lootable
import wiki.ecohub.core.plugin.EcoPlugin

/**
 * Merges mobs as they spawn, and splits or pays out stacks as they die.
 *
 * In `multiplyRewards`: EcoMobs clear the vanilla drops and spawn their own, so the rest of the stack
 * is paid out by rolling their drop table again rather than by copying the list.
 *
 * In `multiplyRewards`: Each mob in the stack is paid out by rolling its loot table for itself, so a
 * one-in-a-hundred drop is one in a hundred sixty-four times over rather than
 * sixty-four of whatever the one mob that died happened to roll.
 *
 * In `multiplyRewards`: Nothing to roll: a mob without a loot table, or one whose drops another
 * plugin has already written. The list it left is the only guide there is.
 *
 * In `multiplyRewards`: Experience isn't rolled - vanilla hands out a fixed amount per mob - so the
 * stack's worth is that amount per mob in it.
 *
 * In `respawnRemainder`: Read off the dying mob, as it is gone by the time the replacement is spawned.
 * Without this the rest of a no-ai stack comes back with its AI, and the rest of
 * a spawner's stack comes back looking like it was never from a spawner.
 *
 * `hideCorpse`: Takes the corpse away a tick after the kill, so the twenty-tick death animation
 * never plays out next to what's left of the stack.
 *
 * Deferred rather than removed here, as taking the entity out during its own death
 * event loses the XP it was about to drop.
 *
 * `rollLoot`: Rolls [mob]'s own loot table [times] over, or null when it hasn't got one.
 *
 * Equipment the dead mob was wearing isn't part of a loot table, so it isn't handed
 * out again - each mob in the stack would have rolled its own gear, and there is no
 * way to know what the rest of them had.
 *
 * `respawnRemainder`: Drops and XP for the dead mob are left alone, and what's left of the stack comes
 * back as a fresh mob at full health. The rest of a placed spawner's stack stays one
 * hit when `spawners.spawn-one-hit` is on.
 */
class StackHandler(
    private val plugin: EcoPlugin,
    private val settings: StackSettings,
    private val stacks: MobStacks,
    private val mobs: MobService,
    private val events: EventDispatcher
) : Listener {
    /**
     * Every spawn method ends up here, so stacking doesn't need wiring per method.
     *
     * A tick later, so whatever spawned the mob has finished setting it up. EcoMobs
     * in particular are only marked as such after the spawn event has been called.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleSpawn(event: CreatureSpawnEvent) {
        val mob = event.entity as? Mob ?: return

        plugin.scheduler.onEntity(mob).run {
            stacks.tryMerge(mob)
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    fun handleDeath(event: EntityDeathEvent) {
        val mob = event.entity as? Mob ?: return

        val size = mob.stack.size
        if (size <= 1) {
            return
        }

        val deathEvent = EcoMobStackDeathEvent(mob, size, settings.killWholeStack)
        events.dispatch(deathEvent)

        if (deathEvent.killWholeStack) {
            multiplyRewards(event, mob, size)
        } else {
            respawnRemainder(mob, size - 1)
        }

        if (settings.hideDeathAnimation) {
            hideCorpse(mob)
        }
    }

    private fun hideCorpse(mob: Mob) {
        plugin.scheduler.atLocation(mob.location).run {
            mob.remove()
        }
    }

    private fun multiplyRewards(event: EntityDeathEvent, mob: Mob, size: Int) {
        val ecoMob = mobs.getMob(mob)

        if (ecoMob != null) {
            val location = mob.location
            val killer = mob.killer

            repeat(size - 1) {
                ecoMob.spawnDrops(location, killer)
            }

            return
        }

        val extra = size - 1

        val rolled = rollLoot(mob, extra)

        if (rolled != null) {
            event.drops.addAll(rolled)
        } else {
            val single = event.drops.map { it.clone() }

            repeat(extra) {
                event.drops.addAll(single.map { drop -> drop.clone() })
            }
        }

        event.droppedExp *= size
    }

    private fun rollLoot(mob: Mob, times: Int): List<ItemStack>? {
        val table = if (times > 0) (mob as? Lootable)?.lootTable else null

        return when {
            times <= 0 -> {
                emptyList()
            }

            table == null -> {
                null
            }

            else -> {
                val context = LootContext.Builder(mob.location)
                    .lootedEntity(mob)
                    .killer(mob.killer)
                    .build()

                val random = Random()
                val rolled = mutableListOf<ItemStack>()

                repeat(times) {
                    rolled += table.populateLoot(random, context)
                }

                rolled
            }
        }
    }

    private fun respawnRemainder(mob: Mob, remaining: Int) {
        val location = mob.location
        val ecoMob = mobs.getMob(mob)
        val type = mob.type

        val wasAware = mob.isAware
        val wasAdult = (mob as? Ageable)?.isAdult != false
        val origin = SpawnerOrigin.readFrom(mob)

        val splitEvent = EcoMobStackSplitEvent(mob, location, remaining)
        if (!events.dispatch(splitEvent)) {
            return
        }

        val left = splitEvent.remaining

        if (left <= 0) {
            return
        }

        plugin.scheduler.atLocation(location).run {
            val spawned = if (ecoMob != null) {
                ecoMob.spawn(location, SpawnReason.NATURAL)?.entity
            } else {
                location.world?.spawnEntity(location, type) as? Mob
            }

            if (spawned != null) {
                spawned.isAware = wasAware

                if (!wasAdult) {
                    (spawned as? Ageable)?.setBaby()
                }

                origin.markOn(spawned)

                if (stacks.originRules().spawnOneHit && origin.isOneHit) {
                    spawned.applySpawnerOneHit()
                }

                spawned.stack.size = left
            }
        }
    }
}
