package wiki.ecohub.ecomobs.spawners.service

import org.bukkit.Material
import org.bukkit.block.CreatureSpawner
import org.bukkit.inventory.ItemStack
import wiki.ecohub.game.item.fast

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
internal fun CreatureSpawner.copyVanillaSettingsInto(data: SpawnerData): Boolean {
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
 *
 * A spawner with nothing in it gives back the plain block, as there is nothing to
 * make a replica of.
 */
fun CreatureSpawner.toReplicaSpawnerItem(): ItemStack {
    if (spawner.isCustomSpawner) {
        return toSpawnerItem()
    }

    val item = ItemStack(Material.SPAWNER)
    val fis = item.fast()

    return if (copyVanillaSettingsInto(fis.spawner)) fis.unwrap() else item
}
