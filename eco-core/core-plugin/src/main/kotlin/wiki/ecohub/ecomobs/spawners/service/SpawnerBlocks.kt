package wiki.ecohub.ecomobs.spawners.service

import org.bukkit.block.CreatureSpawner
import org.bukkit.entity.EntityType

fun CreatureSpawner.applyVanillaSettings(defaults: VanillaSpawnerDefaults) {
    val data = spawner.resolve(defaults)

    if (data.delayMin > maxSpawnDelay) {
        maxSpawnDelay = data.delayMax
        minSpawnDelay = data.delayMin
    } else {
        minSpawnDelay = data.delayMin
        maxSpawnDelay = data.delayMax
    }
    spawnCount = data.spawnCount
    spawnRange = data.spawnRange
    requiredPlayerRange = data.playerRange
    maxNearbyEntities = data.maxNearby
}

/**
 * A spawner's settings as the spawn loop applies them: EcoMobs' own data where it has
 * been written, and the block's own values otherwise.
 *
 * EcoMobs ticks every spawner, including the ones it never placed - dungeon spawners,
 * `/setblock`, world edits - and those carry their settings in the block state alone,
 * so they have to tick as themselves rather than as the EcoMobs defaults.
 */
val CreatureSpawner.effectiveMob: String?
    get() = spawner.mob ?: spawnedType?.run { name.lowercase() }

fun CreatureSpawner.effectiveDelayMin(defaults: VanillaSpawnerDefaults): Int =
    if (spawner.isCustomSpawner) {
        spawner.resolve(defaults).delayMin
    } else {
        orVanillaDefault(
            blockValue = minSpawnDelay,
            stock = VanillaSpawnerDefaults.Stock.DELAY_MIN,
            configured = defaults.delayMin
        )
    }

fun CreatureSpawner.effectiveDelayMax(defaults: VanillaSpawnerDefaults): Int =
    if (spawner.isCustomSpawner) {
        spawner.resolve(defaults).delayMax
    } else {
        orVanillaDefault(
            blockValue = maxSpawnDelay,
            stock = VanillaSpawnerDefaults.Stock.DELAY_MAX,
            configured = defaults.delayMax
        ).coerceAtLeast(effectiveDelayMin(defaults))
    }

fun CreatureSpawner.effectiveSpawnCount(defaults: VanillaSpawnerDefaults): Int =
    if (spawner.isCustomSpawner) {
        spawner.resolve(defaults).spawnCount
    } else {
        orVanillaDefault(
            blockValue = spawnCount,
            stock = VanillaSpawnerDefaults.Stock.SPAWN_COUNT,
            configured = defaults.spawnCount
        )
    }

fun CreatureSpawner.effectiveSpawnRange(defaults: VanillaSpawnerDefaults): Int =
    if (spawner.isCustomSpawner) {
        spawner.resolve(defaults).spawnRange
    } else {
        orVanillaDefault(
            blockValue = spawnRange,
            stock = VanillaSpawnerDefaults.Stock.SPAWN_RANGE,
            configured = defaults.spawnRange
        )
    }

fun CreatureSpawner.effectivePlayerRange(defaults: VanillaSpawnerDefaults): Int =
    if (spawner.isCustomSpawner) {
        spawner.resolve(defaults).playerRange
    } else {
        orVanillaDefault(
            blockValue = requiredPlayerRange,
            stock = VanillaSpawnerDefaults.Stock.PLAYER_RANGE,
            configured = defaults.playerRange
        )
    }

fun CreatureSpawner.effectiveMaxNearby(defaults: VanillaSpawnerDefaults): Int =
    if (spawner.isCustomSpawner) {
        spawner.resolve(defaults).maxNearby
    } else {
        orVanillaDefault(
            blockValue = maxNearbyEntities,
            stock = VanillaSpawnerDefaults.Stock.MAX_NEARBY,
            configured = defaults.maxNearby
        )
    }

/**
 * A block's own spawner value, or the configured vanilla default when the block still
 * has what the server gives every spawner. A value someone changed is theirs to keep.
 */
internal fun orVanillaDefault(blockValue: Int, stock: Int, configured: Int): Int =
    if (blockValue == stock) configured else blockValue

fun entityTypeOrNull(name: String): EntityType? =
    EntityType.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }

/**
 * The spawner as it is tracked in [PlacedSpawners], taken from the block state so the
 * index carries the same data the block does.
 */
fun CreatureSpawner.toPlacedSpawner(): PlacedSpawner =
    PlacedSpawner(
        location = location,
        animationId = spawner.particleAnim,
        mobId = effectiveMob,
        stackSize = spawner.stackSize
    )
