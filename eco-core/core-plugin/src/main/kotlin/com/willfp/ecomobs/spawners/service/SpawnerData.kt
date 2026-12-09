package com.willfp.ecomobs.spawners.service

import org.bukkit.NamespacedKey
import org.bukkit.block.CreatureSpawner
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType
import wiki.ecohub.core.platform.namespacedKeyOf
import wiki.ecohub.game.item.FastItemStack

val spawnerMobKey = namespacedKeyOf(namespace = "ecomobs", key = "spawner_mob")
val entityFromSpawnerKey = namespacedKeyOf(namespace = "ecomobs", key = "from_spawner")
val spawnerDelayMinKey = namespacedKeyOf(namespace = "ecomobs", key = "spawner_delay_min")
val spawnerDelayMaxKey = namespacedKeyOf(namespace = "ecomobs", key = "spawner_delay_max")
val spawnerSpawnCountKey = namespacedKeyOf(namespace = "ecomobs", key = "spawner_spawn_count")
val spawnerSpawnRangeKey = namespacedKeyOf(namespace = "ecomobs", key = "spawner_spawn_range")
val spawnerPlayerRangeKey = namespacedKeyOf(namespace = "ecomobs", key = "spawner_player_range")
val spawnerMaxNearbyKey = namespacedKeyOf(namespace = "ecomobs", key = "spawner_max_nearby")
val spawnerPickupKey = namespacedKeyOf(namespace = "ecomobs", key = "spawner_pickup")
val spawnerParticleAnimKey = namespacedKeyOf(namespace = "ecomobs", key = "spawner_particle_anim")
val spawnerExplosionProofKey = namespacedKeyOf(namespace = "ecomobs", key = "spawner_explosion_proof")
val spawnerStackSizeKey = namespacedKeyOf(namespace = "ecomobs", key = "spawner_stack_size")
val spawnerNoAIKey = namespacedKeyOf(namespace = "ecomobs", key = "spawner_no_ai")
val spawnerAdoptedKey = namespacedKeyOf(namespace = "ecomobs", key = "spawner_adopted")

/**
 * The per-spawner settings that are numbers, which are the ones an adopted spawner can
 * leave unwritten to follow [VanillaSpawnerDefaults] instead.
 */
internal val intKeys = listOf(
    spawnerDelayMinKey,
    spawnerDelayMaxKey,
    spawnerSpawnCountKey,
    spawnerSpawnRangeKey,
    spawnerPlayerRangeKey,
    spawnerMaxNearbyKey
)

/** A spawner's settings, with its defaults filled in. */
data class SpawnerValues(
    val delayMin: Int,
    val delayMax: Int,
    val spawnCount: Int,
    val spawnRange: Int,
    val playerRange: Int,
    val maxNearby: Int,
    val pickup: String
)

/**
 * The values a spawner falls back to when its data has never been written.
 */
object SpawnerDefaults {
    const val DELAY_MIN = 200
    const val DELAY_MAX = 800
    const val SPAWN_COUNT = 4
    const val SPAWN_RANGE = 4
    const val PLAYER_RANGE = 16
    const val MAX_NEARBY = 6
    const val PICKUP = "deny"

    val values = SpawnerValues(
        delayMin = DELAY_MIN,
        delayMax = DELAY_MAX,
        spawnCount = SPAWN_COUNT,
        spawnRange = SPAWN_RANGE,
        playerRange = PLAYER_RANGE,
        maxNearby = MAX_NEARBY,
        pickup = PICKUP
    )
}

private fun PersistentDataContainer.getInt(key: NamespacedKey, default: Int) =
    get(key, PersistentDataType.INTEGER) ?: default

private fun PersistentDataContainer.setInt(key: NamespacedKey, value: Int) =
    set(key, PersistentDataType.INTEGER, value)

internal fun PersistentDataContainer.setOrRemove(key: NamespacedKey, value: String?) {
    if (value == null) remove(key) else set(key, PersistentDataType.STRING, value)
}

/**
 * A spawner's configuration, stored in [pdc].
 *
 * Both spawner items and placed spawner blocks carry their settings the same
 * way, so they share this view rather than each having their own accessors.
 */
@JvmInline
value class SpawnerData(val pdc: PersistentDataContainer) {
    val isCustomSpawner: Boolean
        get() = pdc.has(spawnerMobKey, PersistentDataType.STRING)

    /**
     * Whether this is a vanilla spawner EcoMobs adopted, whose unwritten settings follow
     * [VanillaSpawnerDefaults] rather than [SpawnerDefaults].
     */
    var isAdopted: Boolean
        get() = pdc.get(spawnerAdoptedKey, PersistentDataType.BYTE) == 1.toByte()
        set(value) {
            if (value) pdc.set(spawnerAdoptedKey, PersistentDataType.BYTE, 1) else pdc.remove(spawnerAdoptedKey)
        }

    var mob: String?
        get() = pdc.get(spawnerMobKey, PersistentDataType.STRING)
        set(value) = pdc.setOrRemove(spawnerMobKey, value)

    /** The value written to this spawner, or null to follow the defaults. */
    var delayMin: Int?
        get() = pdc.get(spawnerDelayMinKey, PersistentDataType.INTEGER)
        set(value) = if (value == null) pdc.remove(spawnerDelayMinKey) else pdc.setInt(spawnerDelayMinKey, value)

    /** The value written to this spawner, or null to follow the defaults. */
    var delayMax: Int?
        get() = pdc.get(spawnerDelayMaxKey, PersistentDataType.INTEGER)
        set(value) = if (value == null) pdc.remove(spawnerDelayMaxKey) else pdc.setInt(spawnerDelayMaxKey, value)

    /** The value written to this spawner, or null to follow the defaults. */
    var spawnCount: Int?
        get() = pdc.get(spawnerSpawnCountKey, PersistentDataType.INTEGER)
        set(value) = if (value == null) pdc.remove(spawnerSpawnCountKey) else pdc.setInt(spawnerSpawnCountKey, value)

    /** The value written to this spawner, or null to follow the defaults. */
    var spawnRange: Int?
        get() = pdc.get(spawnerSpawnRangeKey, PersistentDataType.INTEGER)
        set(value) = if (value == null) pdc.remove(spawnerSpawnRangeKey) else pdc.setInt(spawnerSpawnRangeKey, value)

    /** The value written to this spawner, or null to follow the defaults. */
    var playerRange: Int?
        get() = pdc.get(spawnerPlayerRangeKey, PersistentDataType.INTEGER)
        set(value) = if (value == null) pdc.remove(spawnerPlayerRangeKey) else pdc.setInt(spawnerPlayerRangeKey, value)

    /** The value written to this spawner, or null to follow the defaults. */
    var maxNearby: Int?
        get() = pdc.get(spawnerMaxNearbyKey, PersistentDataType.INTEGER)
        set(value) = if (value == null) pdc.remove(spawnerMaxNearbyKey) else pdc.setInt(spawnerMaxNearbyKey, value)

    /** The value written to this spawner, or null to follow the defaults. */
    var pickup: String?
        get() = pdc.get(spawnerPickupKey, PersistentDataType.STRING)
        set(value) = pdc.setOrRemove(spawnerPickupKey, value)

    /**
     * The settings the spawner has: what was written to it, and otherwise
     * [VanillaSpawnerDefaults] for an adopted spawner and [SpawnerDefaults] for the rest.
     *
     * A stack of one is just a spawner, so it carries no data at all.
     */
    fun resolve(defaults: VanillaSpawnerDefaults): SpawnerValues {
        val fallback = if (isAdopted) defaults.values() else SpawnerDefaults.values
        return SpawnerValues(
            delayMin = delayMin ?: fallback.delayMin,
            delayMax = delayMax ?: fallback.delayMax,
            spawnCount = spawnCount ?: fallback.spawnCount,
            spawnRange = spawnRange ?: fallback.spawnRange,
            playerRange = playerRange ?: fallback.playerRange,
            maxNearby = maxNearby ?: fallback.maxNearby,
            pickup = pickup ?: fallback.pickup
        )
    }

    var particleAnim: String?
        get() = pdc.get(spawnerParticleAnimKey, PersistentDataType.STRING)
        set(value) = pdc.setOrRemove(spawnerParticleAnimKey, value)

    var explosionProof: Boolean
        get() = pdc.get(spawnerExplosionProofKey, PersistentDataType.BYTE) == 1.toByte()
        set(value) {
            pdc.set(spawnerExplosionProofKey, PersistentDataType.BYTE, if (value) 1 else 0)
        }

    /**
     * Whether the mobs this spawner spawns have their AI stripped.
     */
    var noAI: Boolean
        get() = pdc.get(spawnerNoAIKey, PersistentDataType.BYTE) == 1.toByte()
        set(value) {
            pdc.set(spawnerNoAIKey, PersistentDataType.BYTE, if (value) 1 else 0)
        }

    /**
     * How many spawners this one stands in for.
     */
    var stackSize: Int
        get() = pdc.getInt(spawnerStackSizeKey, 1)
        set(value) {
            if (value <= 1) {
                pdc.remove(spawnerStackSizeKey)
            } else {
                pdc.setInt(spawnerStackSizeKey, value)
            }
        }

    /**
     * Whether two spawners are identical in everything but stack size, and so can merge.
     */
    fun matches(other: SpawnerData, defaults: VanillaSpawnerDefaults): Boolean =
        mob == other.mob &&
                resolve(defaults) == other.resolve(defaults) &&
                particleAnim == other.particleAnim &&
                explosionProof == other.explosionProof &&
                noAI == other.noAI

    /**
     * Only what was written is copied, so a replica of an adopted spawner carries on
     * following the vanilla defaults rather than freezing them at the time of copying.
     */
    fun copyTo(other: SpawnerData) {
        other.mob = mob
        other.isAdopted = isAdopted

        for (key in intKeys) {
            val value = pdc.get(key, PersistentDataType.INTEGER)
            if (value == null) other.pdc.remove(key) else other.pdc.setInt(key, value)
        }

        other.pdc.setOrRemove(spawnerPickupKey, pdc.get(spawnerPickupKey, PersistentDataType.STRING))
        other.particleAnim = particleAnim
        other.explosionProof = explosionProof
        other.noAI = noAI
        other.stackSize = stackSize
    }
}

val FastItemStack.spawner: SpawnerData
    get() = SpawnerData(persistentDataContainer)

val CreatureSpawner.spawner: SpawnerData
    get() = SpawnerData(persistentDataContainer)
