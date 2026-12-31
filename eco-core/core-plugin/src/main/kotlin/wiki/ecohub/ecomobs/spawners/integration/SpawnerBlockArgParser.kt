package wiki.ecohub.ecomobs.spawners.integration

import org.bukkit.block.Block
import org.bukkit.block.CreatureSpawner
import org.bukkit.block.data.BlockData
import wiki.ecohub.ecomobs.api.spawner.SpawnersManager
import wiki.ecohub.ecomobs.spawners.service.SpawnerData
import wiki.ecohub.ecomobs.spawners.service.SpawnerLookupArguments
import wiki.ecohub.ecomobs.spawners.service.spawner
import wiki.ecohub.game.block.CustomBlock
import wiki.ecohub.game.block.lookup.BlockArgParseResult
import wiki.ecohub.game.block.lookup.BlockArgParser
import wiki.ecohub.game.lookup.LookupArg
import java.util.function.Consumer
import java.util.function.Predicate

/**
 * The arguments of [SpawnerArgParser], on spawner blocks.
 *
 * They are first written to the spawner's item, as a spawner block has no data until it is placed.
 */
@LookupArg(
    usage = "delay:<min>:<max>",
    description = "Sets the range of ticks between spawn cycles.",
    example = "ecomobs:zombie_spawner delay:100:200",
    appliesTo = "EcoMobs spawners"
)
@LookupArg(
    usage = "count:<amount>",
    description = "Sets how many mobs spawn per cycle.",
    example = "ecomobs:zombie_spawner count:6",
    appliesTo = "EcoMobs spawners"
)
@LookupArg(
    usage = "radius:<blocks>",
    description = "Sets how far from the spawner mobs can appear.",
    example = "ecomobs:zombie_spawner radius:8",
    appliesTo = "EcoMobs spawners"
)
@LookupArg(
    usage = "player-radius:<blocks>",
    description = "Sets how close a player has to be for the spawner to run.",
    example = "ecomobs:zombie_spawner player-radius:32",
    appliesTo = "EcoMobs spawners"
)
@LookupArg(
    usage = "max-nearby:<amount>",
    description = "Sets how many of the mob can be nearby before the spawner stops.",
    example = "ecomobs:zombie_spawner max-nearby:20",
    appliesTo = "EcoMobs spawners"
)
@LookupArg(
    usage = "pickup:<mode>",
    description = "Sets whether breaking the spawner gives it back: `allow`, `silk_touch` or `deny`.",
    example = "ecomobs:zombie_spawner pickup:silk_touch",
    appliesTo = "EcoMobs spawners"
)
@LookupArg(
    usage = "explosion-proof",
    description = "Makes the spawner survive explosions.",
    example = "ecomobs:zombie_spawner explosion-proof",
    appliesTo = "EcoMobs spawners"
)
@LookupArg(
    usage = "no-ai",
    description = "Takes the AI away from the mobs that the spawner spawns.",
    example = "ecomobs:zombie_spawner no-ai",
    appliesTo = "EcoMobs spawners"
)
@LookupArg(
    usage = "particle:<animation>",
    description = "Sets the particle animation above the spawner, from `spawner-animations` in EcoMobs' `config.yml`.",
    example = "ecomobs:zombie_spawner particle:spiral_end_rod",
    appliesTo = "EcoMobs spawners"
)
@LookupArg(
    usage = "stack-size:<amount>",
    description = "Sets how many spawners are stacked in the block.",
    example = "ecomobs:zombie_spawner stack-size:8",
    appliesTo = "EcoMobs spawners"
)
class SpawnerBlockArgParser(
    private val arguments: SpawnerLookupArguments,
    private val spawners: SpawnersManager,
    private val writer: SpawnerBlockWriter
) : BlockArgParser {
    override fun parseArguments(args: Array<out String>, blockData: BlockData): BlockArgParseResult? = null

    override fun parseCustomArguments(args: Array<out String>, block: CustomBlock): BlockArgParseResult? {
        val item = (block as? SpawnerBlock)?.run { spawners.createItem(mobId) }
        val data = item?.itemMeta?.run { SpawnerData(persistentDataContainer) } ?: return null
        val applied = arguments.apply(data, args)
        val expected = arguments.valuesOf(data).filterKeys { it in applied }

        return if (expected.isEmpty()) null else BlockArgParseResult(matching(expected), writing(args))
    }

    private fun matching(expected: Map<String, String>): Predicate<Block> = Predicate { test ->
        val values = (test.state as? CreatureSpawner)?.run { arguments.valuesOf(spawner) }.orEmpty()
        expected.all { (attribute, value) -> values[attribute] == value }
    }

    private fun writing(args: Array<out String>): Consumer<Block> = Consumer { placed ->
        writer.write(placed) { arguments.apply(it, args) }
    }
}
