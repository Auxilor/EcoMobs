package wiki.ecohub.ecomobs.spawners.service

import wiki.ecohub.ecomobs.api.spawner.SpawnerSettings
import wiki.ecohub.ecomobs.api.spawner.SpawnersManager
import org.bukkit.Material
import org.bukkit.block.Block
import org.bukkit.block.CreatureSpawner
import org.bukkit.inventory.ItemStack
import wiki.ecohub.game.item.fast

/** Spawner blocks and items, as the API sees them. */
class SpawnerService(
    private val defaults: VanillaSpawnerDefaults
) : SpawnersManager {
    override fun getSettings(block: Block): SpawnerSettings? {
        val state = block.state as? CreatureSpawner ?: return null
        val data = state.spawner

        return SpawnerSettings(
            mob = state.effectiveMob,
            delayMin = state.effectiveDelayMin(defaults),
            delayMax = state.effectiveDelayMax(defaults),
            spawnCount = state.effectiveSpawnCount(defaults),
            spawnRange = state.effectiveSpawnRange(defaults),
            playerRange = state.effectivePlayerRange(defaults),
            maxNearby = state.effectiveMaxNearby(defaults),
            pickup = data.resolve(defaults).pickup,
            particle = data.particleAnim,
            explosionProof = data.explosionProof,
            noAI = data.noAI,
            stackSize = data.stackSize
        )
    }

    override fun getSettings(item: ItemStack): SpawnerSettings? {
        val data = item.fast().spawner

        return if (item.type == Material.SPAWNER && data.isCustomSpawner) data.toSettings(defaults) else null
    }

    override fun createItem(mobId: String): ItemStack {
        val fis = ItemStack(Material.SPAWNER).fast()
        fis.spawner.mob = mobId
        return fis.unwrap()
    }
}

/** The settings [this] holds, with unset values filled in from [defaults]. */
fun SpawnerData.toSettings(defaults: VanillaSpawnerDefaults): SpawnerSettings {
    val values = resolve(defaults)

    return SpawnerSettings(
        mob = mob,
        delayMin = values.delayMin,
        delayMax = values.delayMax,
        spawnCount = values.spawnCount,
        spawnRange = values.spawnRange,
        playerRange = values.playerRange,
        maxNearby = values.maxNearby,
        pickup = values.pickup,
        particle = particleAnim,
        explosionProof = explosionProof,
        noAI = noAI,
        stackSize = stackSize
    )
}
