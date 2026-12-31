package wiki.ecohub.ecomobs.spawners.service

import wiki.ecohub.ecomobs.api.event.EcoMobSpawnerSpawnEvent
import wiki.ecohub.ecomobs.api.mob.SpawnReason
import wiki.ecohub.ecomobs.stacking.service.stack
import java.util.concurrent.ConcurrentHashMap
import org.bukkit.Location
import org.bukkit.entity.Ageable
import org.bukkit.entity.Entity
import org.bukkit.entity.EntityType
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Mob
import wiki.ecohub.game.entity.Entities
import wiki.ecohub.game.entity.getAttribute

/** Puts spawner mobs into the world. */
class SpawnerSpawning(
    private val context: SpawnerContext
) {
    /**
     * Spawns [mob] at [location] as the spawner at [spawnerLocation] would, marking the
     * entity so the rest of the plugin can tell it came from a spawner.
     *
     * [stackSize] above one spawns the mob already standing for that many, which is how a
     * cycle's worth of mobs goes in as one entity while mob stacking is on. A mob that
     * isn't to be a baby is grown up before the stack size goes on, so a cycle's worth of
     * mobs never lands on a baby.
     *
     * The one place [EcoMobSpawnerSpawnEvent] is called from.
     *
     * Returns the mob spawned, or null if nothing was.
     */
    fun spawnFromSpawner(
        spawnerLocation: Location,
        location: Location,
        mob: SpawnerMob,
        stackSize: Int = 1
    ): Entity? {
        val mobId = mob.mobId

        if (!context.events.dispatch(EcoMobSpawnerSpawnEvent(spawnerLocation, mobId, location))) {
            return null
        }

        val ecoMob = context.mobs.getMob(mobId)

        val entity = if (ecoMob != null) {
            ecoMob.spawn(location, SpawnReason.SPAWNER)?.entity
        } else {
            Entities.lookup(mobId).spawn(location)
        }

        entity?.let { mob.origin.markOn(it) }

        if (!context.settings.allowBabies) {
            val askedForBaby = ecoMob?.isBabyByConfig
                ?: mobId.split(" ").any { it.equals("baby", ignoreCase = true) }

            if (!askedForBaby) {
                (entity as? Ageable)?.setAdult()
            }
        }

        if (stackSize > 1) {
            (entity as? Mob)?.let { it.stack.size = stackSize }
        }

        if (mob.noAI) {
            (entity as? Mob)?.applySpawnerNoAI()
        }

        if (!context.settings.allowJockeys) {
            entity?.removeJockeyParts()
        }

        if (context.settings.spawnOneHit && mob.origin.isOneHit) {
            (entity as? LivingEntity)?.applySpawnerOneHit()
        }

        return entity
    }

    private val warnedUnknownMobs = ConcurrentHashMap.newKeySet<String>()

    /**
     * Logs once per mob ID that a spawner is set to a mob that no longer exists, as such a
     * spawner otherwise just stops spawning with nothing to say why.
     */
    fun warnUnknownMob(spawnerLocation: Location, mobId: String) {
        if (!warnedUnknownMobs.add(mobId)) {
            return
        }

        context.plugin.logger.warning(
            "Spawner at ${spawnerLocation.world?.name.orEmpty()} " +
                "${spawnerLocation.blockX}, ${spawnerLocation.blockY}, ${spawnerLocation.blockZ} " +
                "is set to unknown mob '$mobId' and will not spawn anything"
        )
    }

    /**
     * Resolves the EntityType for a mob ID so the vanilla spawner preview spins
     * the correct entity. Handles both plain vanilla IDs (e.g. "zombie", "ZOMBIE") and EcoMob IDs,
     * which fall back to the entity their base mob is built from.
     */
    fun resolveEntityType(mobId: String): EntityType? =
        entityTypeOrNull(mobId) ?: context.mobs.getMob(mobId)?.run { entityTypeOrNull(baseMobId) }
}

/**
 * Takes away the mount or riders a mob was given as it spawned: vanilla's spawn
 * randomisation puts some baby zombies on a chicken and some skeletons on a spider,
 * from a spawner the same as anywhere else.
 *
 * Done after the spawn rather than by cancelling the extra mob's spawn, as vanilla
 * seats the rider before the mount is added to the world, and cancelling the mount
 * would leave the rider sat on something that doesn't exist.
 *
 * Only a mount or rider spawned alongside it is removed. A baby zombie can also claim a
 * chicken that was already standing there, and that chicken is left alone, just
 * without its rider.
 */
internal fun Entity.removeJockeyParts() {
    vehicle?.let { mount ->
        leaveVehicle()

        if (mount.ticksLived <= 1) {
            mount.remove()
        }
    }

    for (rider in passengers) {
        removePassenger(rider)

        if (rider.ticksLived <= 1) {
            rider.remove()
        }
    }
}

/**
 * Takes a spawner mob's mind away without taking its body with it.
 *
 * Vanilla's NoAI tag freezes the whole entity: an unaware mob is still a mob - it falls,
 * it takes knockback, it can be hit about - it simply doesn't think. Which is what the
 * no-ai attribute is for, and why it isn't NoAI.
 *
 * Nothing else NoAI did is brought back with it: the mob still despawns, still collides,
 * still falls and still takes the damage for landing, like any other mob.
 */
fun Mob.applySpawnerNoAI() {
    isAware = false
}

/**
 * Brings a placed spawner's mob down to one heart (2 health), so a hit of 2 damage or
 * more kills it. After the mob has spawned, so it wins over whatever health an EcoMob's
 * config gave it.
 */
fun LivingEntity.applySpawnerOneHit() {
    val maxHealth = getAttribute("minecraft:max_health")
    maxHealth?.baseValue = ONE_HEART
    health = ONE_HEART.coerceAtMost(maxHealth?.value ?: ONE_HEART)
}

private const val ONE_HEART = 2.0
