package wiki.ecohub.ecomobs.spawners.integration

import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.block.Block
import org.bukkit.block.CreatureSpawner
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.ecomobs.spawners.service.SpawnerAttributes
import wiki.ecohub.ecomobs.spawners.service.spawner
import wiki.ecohub.game.block.BlockProvider
import wiki.ecohub.game.block.CustomBlock
import wiki.ecohub.game.block.lookup.EmptyTestableBlock
import wiki.ecohub.game.block.lookup.TestableBlock
import wiki.ecohub.game.lookup.LookupKey

/**
 * Spawners as eco blocks, looked up as `ecomobs:<mob>_spawner` like [SpawnerItems]. Matched on
 * their mob alone, for EcoMobs and vanilla entity types.
 */
@LookupKey("ecomobs:<id>_spawner", description = "Vanilla entity types work too.")
class SpawnerBlocks(
    private val plugin: EcoPlugin,
    private val attributes: SpawnerAttributes,
    private val writer: SpawnerBlockWriter
) : BlockProvider("ecomobs") {
    override fun provideForKey(key: String): TestableBlock {
        val mobId = key.removeSuffix(SPAWNER_SUFFIX)

        return if (mobId == key || !attributes.isValidMob(mobId)) {
            EmptyTestableBlock()
        } else {
            SpawnerBlock(plugin, mobId, writer)
        }
    }
}

/**
 * A spawner of [mobId].
 *
 * The location is cleared before one is placed, so nothing is left of a spawner that was there.
 */
class SpawnerBlock(
    plugin: EcoPlugin,
    val mobId: String,
    writer: SpawnerBlockWriter
) : CustomBlock(
    key = plugin.createNamespacedKey("$mobId$SPAWNER_SUFFIX"),
    test = { block ->
        block.type == Material.SPAWNER &&
            (block.state as? CreatureSpawner)?.run { spawner.mob }.equals(mobId, ignoreCase = true)
    },
    provider = { location -> place(location, mobId, writer) }
) {
    /** It is still a `spawner`, so lookups of the vanilla block keep matching it. */
    override fun shouldMarkAsCustom(): Boolean = false
}

private fun place(location: Location, mobId: String, writer: SpawnerBlockWriter): Block {
    val block = location.block

    block.type = Material.AIR
    block.type = Material.SPAWNER
    writer.write(block) { data ->
        data.mob = mobId
        data.isPlaced = true
    }

    return block
}
