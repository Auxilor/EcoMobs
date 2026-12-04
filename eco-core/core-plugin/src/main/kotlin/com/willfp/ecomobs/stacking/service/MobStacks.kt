package com.willfp.ecomobs.stacking.service

import com.willfp.ecomobs.api.event.EcoMobStackMergeEvent
import com.willfp.ecomobs.api.stack.StacksManager
import com.willfp.ecomobs.core.event.EventDispatcher
import com.willfp.ecomobs.mobs.service.MobService
import com.willfp.ecomobs.mobs.service.ecoMobId
import com.willfp.ecomobs.scheduled.service.scheduledPoint
import org.bukkit.Location
import org.bukkit.entity.Ageable
import org.bukkit.entity.Mob
import org.bukkit.entity.Tameable

/** Merges mobs into stacks, and pays stacks out into the world. */
class MobStacks(
    val settings: StackSettings,
    private val budget: MergeBudget,
    private val mobs: MobService,
    private val events: EventDispatcher
) : StacksManager {
    override val isEnabled: Boolean
        get() = settings.enabled

    override fun getStackSize(entity: Mob): Int = entity.stack.size

    /**
     * Whether [mob] is allowed to stack at all.
     *
     * Only mobs get this far: players, armour stands, items, projectiles and every
     * other entity are ruled out by the type itself.
     */
    fun canStack(mob: Mob): Boolean {
        if (!settings.enabled) {
            return false
        }

        if (!mob.isValid) {
            return false
        }

        if (isBlacklisted(mob)) {
            return false
        }

        if (mob.scheduledPoint != null) {
            return false
        }

        if (settings.excludeTamed && (mob as? Tameable)?.isTamed == true) {
            return false
        }

        if (settings.excludeLeashed && mob.isLeashed) {
            return false
        }

        if (settings.excludeMounted && mob.vehicle != null) {
            return false
        }

        if (settings.excludeRidden && mob.passengers.isNotEmpty()) {
            return false
        }

        // EcoMobs paint their names clientside, so a real one always came from elsewhere.
        // The String form rather than Paper's customName(), which Spigot doesn't have.
        @Suppress("DEPRECATION")
        if (settings.excludeNamed && mob.ecoMobId == null && mob.customName != null) {
            return false
        }

        return true
    }

    private fun isBlacklisted(mob: Mob): Boolean {
        if (settings.blacklist.isEmpty()) {
            return false
        }

        if (mob.type in settings.blacklistTypes) {
            return true
        }

        val ecoMobId = mob.ecoMobId?.lowercase() ?: return false

        return ecoMobId in settings.blacklist
    }

    /**
     * A mob's kind as one string: what stacks with what. Mobs of the same kind stack
     * together, and babies are kept out of adult stacks unless the config says otherwise.
     *
     * [tryMerge] compares the parts of this directly rather than building the string per
     * mob it looks at, so this is for callers that want the value itself.
     */
    fun stackKey(mob: Mob): String {
        val id = mob.ecoMobId ?: mob.type.name.lowercase()

        if (!settings.matchAge) {
            return id
        }

        val isAdult = (mob as? Ageable)?.isAdult ?: true

        return "$id:$isAdult"
    }

    /**
     * Merges [mob] into a stack near it that has room, returning whether it was
     * absorbed. The absorbed mob is removed; the stack it joined grows by its size.
     *
     * Costs one of the tick's merges from [MergeBudget], so a flood of mobs is stacked
     * over several ticks rather than all at once.
     */
    fun tryMerge(mob: Mob): Boolean {
        if (!canStack(mob)) {
            return false
        }

        val size = mob.stack.size
        val maxSize = settings.maxSize

        if (size >= maxSize) {
            return false
        }

        // Taken before the search, as the search is the expensive part and the whole
        // point of the budget is to not do it a hundred thousand times in one tick.
        if (!budget.take()) {
            return false
        }

        val radius = settings.radius
        val type = mob.type
        val ecoMobId = mob.ecoMobId
        val isAdult = isAdult(mob)

        // The first stack that fits rather than the nearest one, as picking the nearest
        // means running every check against every mob standing nearby - which is how a
        // wall of spawners used to hold the server thread for a minute at a time.
        val target = mob.getNearbyEntities(radius, radius, radius)
            .firstOrNull {
                it is Mob &&
                        it.type == type &&
                        it.uniqueId != mob.uniqueId &&
                        it.stack.size + size <= maxSize &&
                        (!settings.matchAge || isAdult(it) == isAdult) &&
                        it.ecoMobId == ecoMobId &&
                        canStack(it)
            } as? Mob
            ?: return false

        val mergeEvent = EcoMobStackMergeEvent(mob, target, target.stack.size + size)
        if (!events.dispatch(mergeEvent)) {
            return false
        }

        target.stack.size += size
        remove(mob)

        return true
    }

    /**
     * Adds up to [amount] mobs of [mobId] to the nearest stack around [location] with
     * room for them, returning how many were taken. Zero means there was no stack there
     * to join.
     *
     * This is how a spawner puts a whole cycle into the world without putting an entity
     * per mob into it: the mobs become stack size on something already standing there.
     * Nothing is spawned, so [EcoMobStackMergeEvent] is not called - no mob was absorbed
     * into another.
     */
    fun addToNearbyStack(location: Location, mobId: String, amount: Int): Int {
        if (!settings.enabled || amount <= 0) {
            return 0
        }

        val world = location.world ?: return 0
        val radius = settings.radius
        val maxSize = settings.maxSize

        val target = world.getNearbyEntities(location, radius, radius, radius)
            .firstOrNull {
                it is Mob &&
                        it.stack.size < maxSize &&
                        isKind(it, mobId) &&
                        canStack(it)
            } as? Mob
            ?: return 0

        val taken = minOf(amount, maxSize - target.stack.size)

        target.stack.size += taken

        return taken
    }

    /**
     * Whether [mob] is what a spawner set to [mobId] spawns, for both EcoMobs and plain
     * entity types. Babies are left out while babies keep their own stacks, as the mobs
     * a spawner makes are adults.
     */
    private fun isKind(mob: Mob, mobId: String): Boolean {
        if (settings.matchAge && !isAdult(mob)) {
            return false
        }

        val ecoMobId = mob.ecoMobId

        if (ecoMobId != null) {
            return ecoMobId.equals(mobId, ignoreCase = true)
        }

        return mob.type.name.equals(mobId, ignoreCase = true)
    }

    /**
     * Whether [mob] counts as grown. Anything that was never a baby is one.
     */
    private fun isAdult(mob: Mob): Boolean =
        (mob as? Ageable)?.isAdult ?: true

    /**
     * Removes an absorbed mob, going through EcoMobs' own despawn so its tracking and
     * tick handlers are torn down with it.
     */
    private fun remove(mob: Mob) {
        val living = mobs.getLivingMob(mob)

        if (living != null) {
            living.despawn()
        } else {
            mob.remove()
        }
    }
}
