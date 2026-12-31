package wiki.ecohub.ecomobs.spawners.service

import wiki.ecohub.ecomobs.api.spawner.SpawnerSettings

private val LOOKUP_ATTRIBUTES: Map<String, (SpawnerSettings) -> String> = mapOf(
    "delay" to { "${it.delayMin}:${it.delayMax}" },
    "radius" to { it.spawnRange.toString() },
    "player-radius" to { it.playerRange.toString() },
    "count" to { it.spawnCount.toString() },
    "max-nearby" to { it.maxNearby.toString() },
    "pickup" to { it.pickup },
    "explosion-proof" to { it.explosionProof.toString() },
    "no-ai" to { it.noAI.toString() },
    "particle" to { it.particle ?: "none" },
    "stack-size" to { it.stackSize.toString() }
)

private val FLAGS = setOf("explosion-proof", "no-ai")

/** The spawner attributes given as lookup arguments, read the same way for items and blocks. */
class SpawnerLookupArguments(
    private val attributes: SpawnerAttributes,
    private val defaults: VanillaSpawnerDefaults
) {
    /**
     * Writes [args] to [data]. Values that an attribute doesn't take are ignored.
     *
     * @return The attributes that were written.
     */
    fun apply(data: SpawnerData, args: Array<out String>): Set<String> =
        args.mapNotNull { applyArgument(data, it) }.toSet()

    private fun applyArgument(data: SpawnerData, argument: String): String? {
        val parts = argument.split(":")
        val attribute = parts.first().lowercase()
        val values = parts.drop(1).ifEmpty { if (isFlag(attribute)) listOf("true") else emptyList() }

        return attribute.takeIf { it in LOOKUP_ATTRIBUTES && attributes.apply(data, it, values) }
    }

    /** The argument value of every attribute of [data], or nothing if it isn't an EcoMobs spawner. */
    fun valuesOf(data: SpawnerData): Map<String, String> =
        if (data.isCustomSpawner) valuesOf(data.toSettings(defaults)) else emptyMap()

    fun valuesOf(settings: SpawnerSettings): Map<String, String> =
        LOOKUP_ATTRIBUTES.mapValues { (_, read) -> read(settings) }

    /** Whether [attribute] is on or off, so it can be given without a value. */
    fun isFlag(attribute: String): Boolean = attribute in FLAGS
}
