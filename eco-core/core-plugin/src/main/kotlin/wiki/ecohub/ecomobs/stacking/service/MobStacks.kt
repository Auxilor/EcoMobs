package wiki.ecohub.ecomobs.stacking.service

import wiki.ecohub.ecomobs.api.event.EcoMobStackMergeEvent
import wiki.ecohub.ecomobs.api.stack.StacksManager
import wiki.ecohub.ecomobs.core.event.EventDispatcher
import wiki.ecohub.ecomobs.mobs.service.MobService
import wiki.ecohub.ecomobs.mobs.service.ecoMobId
import wiki.ecohub.ecomobs.scheduled.service.scheduledPoint
import wiki.ecohub.ecomobs.spawners.service.SpawnerOrigin
import wiki.ecohub.ecomobs.spawners.service.SpawnerOriginRules
import org.bukkit.Location
import org.bukkit.entity.Ageable
import org.bukkit.entity.Mob
import org.bukkit.entity.Tameable

/**
 * Merges mobs into stacks, and pays stacks out into the world.
 *
 * `isKind`: Whether [mob] is what a spawner set to [mobId] spawns, for both EcoMobs and plain
 * entity types. Babies are left out while babies keep their own stacks, as the mobs
 * a spawner makes are adults.
 *
 * `isAdult`: Whether [mob] counts as grown. Anything that was never a baby is one.
 *
 * [originRules] are the settings that keep mobs from different spawners apart, read
 * each time so a reload reaches them.
 *
 * `remove`: Removes an absorbed mob, going through EcoMobs' own despawn so its tracking and
 * tick handlers are torn down with it.
 */
class MobStacks(
    val settings: StackSettings,
    private val budget: MergeBudget,
    private val mobs: MobService,
    private val events: EventDispatcher,
    val originRules: () -> SpawnerOriginRules = { SpawnerOriginRules.NONE }
) : StacksManager {
    override val isEnabled: Boolean
        get() = settings.enabled

    override fun getStackSize(entity: Mob): Int = entity.stack.size

    /**
     * Whether [mob] is allowed to stack at all.
     *
     * Only mobs get this far: players, armour stands, items, projectiles and every
     * other entity are ruled out by the type itself.
     *
     * EcoMobs paint their names clientside, so a real one always came from elsewhere.
     * The String form rather than Paper's customName(), which Spigot doesn't have.
     */
    fun canStack(mob: Mob): Boolean {
        val isFree = settings.enabled && mob.isValid && mob.scheduledPoint == null

        val origin = SpawnerOrigin.readFrom(mob)
        val hasStackableOrigin = (!settings.spawnerMobsOnly || origin.fromSpawner) &&
            (settings.naturalSpawnerMobs || !origin.fromNaturalSpawner)

        return isFree && hasStackableOrigin && !isBlacklisted(mob) && !isExcluded(mob)
    }

    @Suppress("DEPRECATION")
    private fun isExcluded(mob: Mob): Boolean = when {
        settings.excludeTamed && (mob as? Tameable)?.isTamed == true -> true
        settings.excludeLeashed && mob.isLeashed -> true
        settings.excludeMounted && mob.vehicle != null -> true
        settings.excludeRidden && mob.passengers.isNotEmpty() -> true
        else -> settings.excludeNamed && mob.ecoMobId == null && mob.customName != null
    }

    private fun isBlacklisted(mob: Mob): Boolean = when {
        settings.blacklist.isEmpty() -> false
        mob.type in settings.blacklistTypes -> true
        else -> mob.ecoMobId?.run { lowercase() in settings.blacklist } == true
    }

    /**
     * A mob's kind as one string: what stacks with what. Mobs of the same kind stack
     * together, and babies are kept out of adult stacks unless the config says otherwise.
     *
     * [tryMerge] compares the parts of this directly rather than building the string per
     * mob it looks at, so this is for callers that want the value itself.
     */
    fun stackKey(mob: Mob): String {
        val id = kindOf(mob)

        if (!settings.matchAge) {
            return id
        }

        val isAdult = (mob as? Ageable)?.isAdult != false

        return "$id:$isAdult"
    }

    private fun kindOf(mob: Mob): String =
        mob.ecoMobId ?: mob.type.name.lowercase()

    /**
     * Merges [mob] into a stack near it that has room, returning whether it was
     * absorbed. The absorbed mob is removed; the stack it joined grows by its size.
     *
     * Costs one of the tick's merges from [MergeBudget], so a flood of mobs is stacked
     * over several ticks rather than all at once.
     *
     * Taken before the search, as the search is the expensive part and the whole
     * point of the budget is to not do it a hundred thousand times in one tick.
     *
     * The first stack that fits rather than the nearest one, as picking the nearest
     * means running every check against every mob standing nearby - which is how a
     * wall of spawners used to hold the server thread for a minute at a time.
     */
    fun tryMerge(mob: Mob): Boolean {
        val size = mob.stack.size
        val target = if (canStack(mob) && size < settings.maxSizeFor(kindOf(mob)) && budget.take()) findMergeTarget(mob, size) else null

        return if (target != null && events.dispatch(EcoMobStackMergeEvent(mob, target, target.stack.size + size))) {
            target.stack.size += size
            remove(mob)
            true
        } else {
            false
        }
    }

    private fun findMergeTarget(mob: Mob, size: Int): Mob? {
        val radius = settings.radius
        val maxSize = settings.maxSizeFor(kindOf(mob))
        val type = mob.type
        val ecoMobId = mob.ecoMobId
        val isAdult = isAdult(mob)
        val origin = SpawnerOrigin.readFrom(mob)
        val rules = originRules()

        return mob.getNearbyEntities(radius, radius, radius)
            .firstOrNull { entity ->
                entity is Mob &&
                    entity.type == type &&
                    entity.uniqueId != mob.uniqueId &&
                    entity.stack.size + size <= maxSize &&
                    (!settings.matchAge || isAdult(entity) == isAdult) &&
                    entity.ecoMobId == ecoMobId &&
                    origin.canShareStackWith(SpawnerOrigin.readFrom(entity), rules) &&
                    canStack(entity)
            } as? Mob
    }

    /**
     * Adds up to [amount] mobs of [mobId] to the nearest stack around [location] with
     * room for them, returning how many were taken. Zero means there was no stack there
     * with room, whether there was none at all or only full ones.
     *
     * This is how a spawner puts a whole cycle into the world without putting an entity
     * per mob into it: the mobs become stack size on something already standing there.
     * Nothing is spawned, so [EcoMobStackMergeEvent] is not called - no mob was absorbed
     * into another. Only a stack whose mobs share [origin]'s treatment is joined.
     */
    fun addToNearbyStack(location: Location, mobId: String, amount: Int, origin: SpawnerOrigin): Int {
        val world = location.world
        val rules = originRules()
        val radius = settings.radius
        val maxSize = settings.maxSizeFor(mobId)

        val target = if (settings.enabled && amount > 0 && world != null) {
            world.getNearbyEntities(location, radius, radius, radius)
                .firstOrNull { entity ->
                    entity is Mob &&
                        entity.stack.size < maxSize &&
                        isKind(entity, mobId) &&
                        origin.canShareStackWith(SpawnerOrigin.readFrom(entity), rules) &&
                        canStack(entity)
                } as? Mob
        } else {
            null
        }

        val taken = if (target != null) minOf(a = amount, b = maxSize - target.stack.size) else 0

        if (target != null) {
            target.stack.size += taken
        }

        return taken
    }

    private fun isKind(mob: Mob, mobId: String): Boolean {
        val ecoMobId = mob.ecoMobId

        return when {
            settings.matchAge && !isAdult(mob) -> false
            ecoMobId != null -> ecoMobId.equals(mobId, ignoreCase = true)
            else -> mob.type.name.equals(mobId, ignoreCase = true)
        }
    }

    private fun isAdult(mob: Mob): Boolean =
        (mob as? Ageable)?.isAdult != false

    private fun remove(mob: Mob) {
        val living = mobs.getLivingMob(mob)

        if (living != null) {
            living.despawn()
        } else {
            mob.remove()
        }
    }
}
