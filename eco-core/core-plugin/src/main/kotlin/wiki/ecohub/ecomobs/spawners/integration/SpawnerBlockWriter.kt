package wiki.ecohub.ecomobs.spawners.integration

import org.bukkit.block.Block
import org.bukkit.block.CreatureSpawner
import wiki.ecohub.ecomobs.spawners.service.PlacedSpawners
import wiki.ecohub.ecomobs.spawners.service.SpawnerContext
import wiki.ecohub.ecomobs.spawners.service.SpawnerData
import wiki.ecohub.ecomobs.spawners.service.SpawnerSpawning
import wiki.ecohub.ecomobs.spawners.service.applyVanillaSettings
import wiki.ecohub.ecomobs.spawners.service.spawner
import wiki.ecohub.ecomobs.spawners.ui.SpawnerHolograms

/** Changes the settings of placed spawners, and everything that follows from them. */
class SpawnerBlockWriter(
    private val context: SpawnerContext,
    private val placedSpawners: PlacedSpawners,
    private val holograms: SpawnerHolograms,
    private val spawning: SpawnerSpawning
) {
    /** Applies [edit] to the spawner at [block], if there is one. */
    fun write(block: Block, edit: (SpawnerData) -> Unit) {
        val state = block.state as? CreatureSpawner ?: return

        edit(state.spawner)
        state.applyVanillaSettings(context.settings.vanilla)
        state.spawner.mob?.let(spawning::resolveEntityType)?.let { state.spawnedType = it }
        state.update()

        placedSpawners.sync(state)
        holograms.refresh(block.location)
    }
}
