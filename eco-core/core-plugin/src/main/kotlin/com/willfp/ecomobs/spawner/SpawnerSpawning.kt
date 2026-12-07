package com.willfp.ecomobs.spawner

import com.willfp.eco.core.entities.Entities
import com.willfp.ecomobs.event.EcoMobSpawnerSpawnEvent
import com.willfp.ecomobs.mob.EcoMobs
import com.willfp.ecomobs.mob.SpawnReason
import com.willfp.ecomobs.mob.impl.ConfigDrivenEcoMob
import com.willfp.ecomobs.plugin
import com.willfp.ecomobs.stacking.stack
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.attribute.Attribute
import org.bukkit.entity.Ageable
import org.bukkit.entity.Entity
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Mob
import org.bukkit.persistence.PersistentDataType
import java.util.concurrent.ConcurrentHashMap

/**
 * Spawns [mobId] at [location] as the spawner at [spawnerLocation] would, marking the
 * entity so the rest of the plugin can tell it came from a spawner.
 *
 * With [noAI], the mob is spawned inert, exactly as vanilla's NoAI does.
 *
 * [stackSize] above one spawns the mob already standing for that many, which is how a
 * cycle's worth of mobs goes in as one entity while mob stacking is on.
 *
 * [natural] marks the mob as coming from a spawner no player has placed, which is what
 * `stacking.natural-spawner-mobs` goes by.
 *
 * The one place [EcoMobSpawnerSpawnEvent] is called from.
 *
 * Returns the mob spawned, or null if nothing was.
 */
fun spawnFromSpawner(
    spawnerLocation: Location,
    location: Location,
    mobId: String,
    noAI: Boolean = false,
    stackSize: Int = 1,
    natural: Boolean = false
): Entity? {
    val spawnEvent = EcoMobSpawnerSpawnEvent(spawnerLocation, mobId, location)
    Bukkit.getPluginManager().callEvent(spawnEvent)

    if (spawnEvent.isCancelled) {
        return null
    }

    val ecoMob = EcoMobs[mobId]

    val entity = if (ecoMob != null) {
        ecoMob.spawn(location, SpawnReason.SPAWNER)?.entity
    } else {
        Entities.lookup(mobId).spawn(location)
    }

    entity?.persistentDataContainer?.set(entityFromSpawnerKey, PersistentDataType.BYTE, 1)

    if (natural) {
        entity?.persistentDataContainer?.set(entityFromNaturalSpawnerKey, PersistentDataType.BYTE, 1)
    }

    // Before the stack size goes on, so a cycle's worth of mobs never lands on a baby.
    if (!SpawnerSettings.allowBabies) {
        val askedForBaby = (ecoMob as? ConfigDrivenEcoMob)?.isBabyByConfig
            ?: mobId.split(" ").any { it.equals("baby", ignoreCase = true) }

        if (!askedForBaby) {
            (entity as? Ageable)?.setAdult()
        }
    }

    if (stackSize > 1) {
        (entity as? Mob)?.let { it.stack.size = stackSize }
    }

    if (noAI) {
        (entity as? Mob)?.applySpawnerNoAI()
    }

    if (!SpawnerSettings.allowJockeys) {
        entity?.removeJockeyParts()
    }

    if (SpawnerSettings.spawnOneHit && !natural) {
        (entity as? LivingEntity)?.applySpawnerOneHit()
    }

    return entity
}

/**
 * Brings a placed spawner's mob down to one heart, so any hit kills it. After the mob
 * has spawned, so it wins over whatever health an EcoMob's config gave it.
 */
fun LivingEntity.applySpawnerOneHit() {
    getAttribute(Attribute.MAX_HEALTH)?.baseValue = ONE_HEART
    health = ONE_HEART.coerceAtMost(getAttribute(Attribute.MAX_HEALTH)?.value ?: ONE_HEART)
}

private const val ONE_HEART = 2.0

private val warnedUnknownMobs = ConcurrentHashMap.newKeySet<String>()

/**
 * Logs once per mob ID that a spawner is set to a mob that no longer exists, as such a
 * spawner otherwise just stops spawning with nothing to say why.
 */
internal fun warnUnknownMob(spawnerLocation: Location, mobId: String) {
    if (!warnedUnknownMobs.add(mobId)) {
        return
    }

    plugin.logger.warning(
        "Spawner at ${spawnerLocation.world?.name.orEmpty()} ${spawnerLocation.blockX}, ${spawnerLocation.blockY}, " +
            "${spawnerLocation.blockZ} is set to unknown mob '$mobId' and will not spawn anything"
    )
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
private fun Entity.removeJockeyParts() {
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
