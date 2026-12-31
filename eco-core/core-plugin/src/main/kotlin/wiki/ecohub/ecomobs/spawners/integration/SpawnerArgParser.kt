package wiki.ecohub.ecomobs.spawners.integration

import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.ItemMeta
import wiki.ecohub.ecomobs.api.spawner.SpawnerSettings
import wiki.ecohub.ecomobs.spawners.service.SpawnerData
import wiki.ecohub.ecomobs.spawners.service.SpawnerDefaults
import wiki.ecohub.ecomobs.spawners.service.SpawnerLookupArguments
import wiki.ecohub.ecomobs.spawners.service.spawner
import wiki.ecohub.game.item.editItemMeta
import wiki.ecohub.game.item.fast
import wiki.ecohub.game.item.lookup.LookupArgParser
import wiki.ecohub.game.lookup.LookupArg
import java.util.function.Predicate

private val DEFAULT_SETTINGS = SpawnerDefaults.values.run {
    SpawnerSettings(
        mob = null,
        delayMin = delayMin,
        delayMax = delayMax,
        spawnCount = spawnCount,
        spawnRange = spawnRange,
        playerRange = playerRange,
        maxNearby = maxNearby,
        pickup = pickup,
        particle = null,
        explosionProof = false,
        noAI = false,
        stackSize = 1
    )
}

/**
 * The spawner attributes on a spawner lookup, named as they are in `/ecomobs spawner modify`:
 * `ecomobs:zombie_spawner delay:100:200 count:6 no-ai`.
 *
 * A lookup only matches spawners that have the same value for every attribute it gives. Values
 * that an attribute doesn't take are ignored.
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
    description = "Sets how many spawners the item stands in for. This is not the item amount.",
    example = "ecomobs:zombie_spawner stack-size:8",
    appliesTo = "EcoMobs spawners"
)
class SpawnerArgParser(
    private val arguments: SpawnerLookupArguments
) : LookupArgParser {
    override fun parseArguments(args: Array<out String>, item: ItemStack): Predicate<ItemStack>? {
        if (valuesOf(item).isEmpty()) return null

        val applied = mutableSetOf<String>()

        item.editItemMeta<ItemMeta> { meta ->
            applied += arguments.apply(SpawnerData(meta.persistentDataContainer), args)
        }

        return valuesOf(item).filterKeys { it in applied }.takeIf { it.isNotEmpty() }?.let(::matching)
    }

    private fun matching(expected: Map<String, String>): Predicate<ItemStack> = Predicate { test ->
        val values = valuesOf(test)
        expected.all { (attribute, value) -> values[attribute] == value }
    }

    /**
     * Only what a plain spawner lookup would not have is written. That includes the settings an
     * adopted spawner takes from the vanilla defaults, as the lookup makes one that isn't adopted.
     */
    override fun serializeBack(item: ItemStack): String? {
        val plain = arguments.valuesOf(DEFAULT_SETTINGS)

        return valuesOf(item)
            .filter { (attribute, value) -> value != plain[attribute] }
            .map { (attribute, value) -> if (arguments.isFlag(attribute)) attribute else "$attribute:$value" }
            .joinToString(" ")
            .ifEmpty { null }
    }

    private fun valuesOf(item: ItemStack): Map<String, String> =
        if (item.type == Material.SPAWNER) arguments.valuesOf(item.fast().spawner) else emptyMap()
}
