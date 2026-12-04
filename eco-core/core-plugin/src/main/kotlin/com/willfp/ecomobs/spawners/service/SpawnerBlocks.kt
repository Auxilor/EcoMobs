package com.willfp.ecomobs.spawners.service

import org.bukkit.Material
import org.bukkit.block.CreatureSpawner
import org.bukkit.entity.EntityType
import org.bukkit.inventory.ItemStack
import wiki.ecohub.game.item.fast

fun CreatureSpawner.applyVanillaSettings(defaults: VanillaSpawnerDefaults) {
    val data = spawner.resolve(defaults)

    minSpawnDelay = data.delayMin
    maxSpawnDelay = data.delayMax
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
    get() = spawner.mob ?: spawnedType?.name?.lowercase()

fun CreatureSpawner.effectiveDelayMin(defaults: VanillaSpawnerDefaults): Int =
    if (spawner.isCustomSpawner) {
        spawner.resolve(defaults).delayMin
    } else {
        orVanillaDefault(minSpawnDelay, VanillaSpawnerDefaults.Stock.DELAY_MIN, defaults.delayMin)
    }

fun CreatureSpawner.effectiveDelayMax(defaults: VanillaSpawnerDefaults): Int =
    if (spawner.isCustomSpawner) {
        spawner.resolve(defaults).delayMax
    } else {
        orVanillaDefault(maxSpawnDelay, VanillaSpawnerDefaults.Stock.DELAY_MAX, defaults.delayMax)
    }

fun CreatureSpawner.effectiveSpawnCount(defaults: VanillaSpawnerDefaults): Int =
    if (spawner.isCustomSpawner) {
        spawner.resolve(defaults).spawnCount
    } else {
        orVanillaDefault(spawnCount, VanillaSpawnerDefaults.Stock.SPAWN_COUNT, defaults.spawnCount)
    }

fun CreatureSpawner.effectiveSpawnRange(defaults: VanillaSpawnerDefaults): Int =
    if (spawner.isCustomSpawner) {
        spawner.resolve(defaults).spawnRange
    } else {
        orVanillaDefault(spawnRange, VanillaSpawnerDefaults.Stock.SPAWN_RANGE, defaults.spawnRange)
    }

fun CreatureSpawner.effectivePlayerRange(defaults: VanillaSpawnerDefaults): Int =
    if (spawner.isCustomSpawner) {
        spawner.resolve(defaults).playerRange
    } else {
        orVanillaDefault(requiredPlayerRange, VanillaSpawnerDefaults.Stock.PLAYER_RANGE, defaults.playerRange)
    }

fun CreatureSpawner.effectiveMaxNearby(defaults: VanillaSpawnerDefaults): Int =
    if (spawner.isCustomSpawner) {
        spawner.resolve(defaults).maxNearby
    } else {
        orVanillaDefault(maxNearbyEntities, VanillaSpawnerDefaults.Stock.MAX_NEARBY, defaults.maxNearby)
    }

/**
 * A block's own spawner value, or the configured vanilla default when the block still
 * has what the server gives every spawner. A value someone changed is theirs to keep.
 */
private fun orVanillaDefault(blockValue: Int, stock: Int, configured: Int): Int =
    if (blockValue == stock) configured else blockValue

fun entityTypeOrNull(name: String): EntityType? =
    EntityType.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }

/**
 * The spawner as it is tracked in [PlacedSpawners], taken from the block state so the
 * index carries the same data the block does.
 */
fun CreatureSpawner.toPlacedSpawner(): PlacedSpawner =
    PlacedSpawner(location, spawner.particleAnim, effectiveMob, spawner.stackSize)

/**
 * Writes this spawner's own settings into EcoMobs' data, for a spawner that has never
 * carried any - a dungeon spawner, a `/setblock`, a world edit.
 *
 * Ticking never needed this, as the loop reads whichever of the two a spawner has. What
 * does need it is everything that only EcoMobs spawners can do: stacking, holograms,
 * pickup rules, the attribute commands. All of those live in the data, so a spawner has
 * to have some.
 *
 * Does nothing to a spawner that already has data, or to one with no mob to copy.
 * Returns whether anything was written.
 */
fun CreatureSpawner.adoptVanillaSettings(): Boolean {
    if (spawner.isCustomSpawner) {
        return false
    }

    return copyVanillaSettingsInto(spawner)
}

/**
 * Marks [data] as an adopted copy of this block's spawner. False when there is no mob
 * to copy.
 *
 * Values the block still has at the server's stock are left unwritten, so they follow
 * `spawners.vanilla-spawners` and pick up any change to it on reload. Only the values
 * someone changed on the block - a map maker's custom NBT - are written, and kept.
 */
private fun CreatureSpawner.copyVanillaSettingsInto(data: SpawnerData): Boolean {
    data.mob = effectiveMob ?: return false
    data.isAdopted = true

    val stock = VanillaSpawnerDefaults.Stock

    if (minSpawnDelay != stock.DELAY_MIN) data.delayMin = minSpawnDelay
    if (maxSpawnDelay != stock.DELAY_MAX) data.delayMax = maxSpawnDelay
    if (spawnCount != stock.SPAWN_COUNT) data.spawnCount = spawnCount
    if (spawnRange != stock.SPAWN_RANGE) data.spawnRange = spawnRange
    if (requiredPlayerRange != stock.PLAYER_RANGE) data.playerRange = requiredPlayerRange
    if (maxNearbyEntities != stock.MAX_NEARBY) data.maxNearby = maxNearbyEntities

    return true
}

/**
 * The spawner as an item, carrying its whole stack unless [stackSize] says otherwise.
 */
fun CreatureSpawner.toSpawnerItem(stackSize: Int = spawner.stackSize): ItemStack {
    val item = ItemStack(Material.SPAWNER)
    val fis = item.fast()
    spawner.copyTo(fis.spawner)
    fis.spawner.stackSize = stackSize
    return fis.unwrap()
}

/**
 * The spawner as an EcoMobs spawner item, whichever kind of spawner it is.
 *
 * A spawner with no EcoMobs data - a dungeon spawner - would otherwise give back the
 * plain block, which carries no mob and so stacks with nothing and places as an empty
 * spawner. This copies its own settings into the item instead, so what you get back is
 * the spawner you were looking at.
 */
fun CreatureSpawner.toReplicaSpawnerItem(): ItemStack {
    if (spawner.isCustomSpawner) {
        return toSpawnerItem()
    }

    val item = ItemStack(Material.SPAWNER)
    val fis = item.fast()

    // A spawner with nothing in it gives back the plain block, as there is nothing to
    // make a replica of.
    if (!copyVanillaSettingsInto(fis.spawner)) {
        return item
    }

    return fis.unwrap()
}
