package wiki.ecohub.ecomobs.spawners.service

import wiki.ecohub.ecomobs.mobs.service.MobService
import org.bukkit.entity.EntityType

val PICKUP_VALUES = listOf("allow", "silk_touch", "deny")

private val INT_ATTRIBUTES: Map<String, (SpawnerData, Int) -> Unit> = mapOf(
    "radius" to { data, value -> data.spawnRange = value },
    "player-radius" to { data, value -> data.playerRange = value },
    "count" to { data, value -> data.spawnCount = value },
    "max-nearby" to { data, value -> data.maxNearby = value },
    "stack-size" to { data, value -> data.stackSize = value }
)

private val BOOLEAN_ATTRIBUTES: Map<String, (SpawnerData, Boolean) -> Unit> = mapOf(
    "explosion-proof" to { data, value -> data.explosionProof = value },
    "no-ai" to { data, value -> data.noAI = value }
)

/** The attributes a spawner exposes to commands. */
val SPAWNER_ATTRIBUTES = setOf(
    "mob",
    "delay",
    "radius",
    "player-radius",
    "count",
    "max-nearby",
    "pickup",
    "particle",
    "explosion-proof",
    "no-ai",
    "stack-size"
)

/**
 * The attributes a spawner exposes to commands, applied the same way to
 * spawner items and to placed spawner blocks.
 */
class SpawnerAttributes(
    private val mobs: MobService,
    private val animations: SpawnerAnimations
) {
    fun valueCount(attribute: String): Int = if (attribute == "delay") 2 else 1

    /**
     * The values [attribute] takes, as shown to a player who left them out.
     */
    fun usage(attribute: String): String = when (attribute) {
        "mob" -> "<mob>"
        "delay" -> "<min ticks> <max ticks>"
        "radius", "player-radius" -> "<blocks>"
        "count", "max-nearby", "stack-size" -> "<amount>"
        "pickup" -> "<${PICKUP_VALUES.joinToString("|")}>"
        "particle" -> "<animation|none>"
        "explosion-proof", "no-ai" -> "<true|false>"
        else -> "<value>"
    }

    fun isValidMob(mobId: String): Boolean =
        mobs.getMob(mobId) != null || entityTypeOrNull(mobId) != null

    fun apply(data: SpawnerData, attribute: String, args: List<String>): Boolean {
        val first = args.getOrNull(0)

        return when (attribute) {
            "mob" -> {
                setIfValid(first?.takeIf { isValidMob(it) }) { data.mob = it }
            }

            "delay" -> {
                setIfValid(delayRange(args)) { (delayMin, delayMax) ->
                    data.delayMin = delayMin
                    data.delayMax = delayMax
                }
            }

            in INT_ATTRIBUTES -> {
                setIfValid(positiveInt(first)) { INT_ATTRIBUTES.getValue(attribute)(data, it) }
            }

            "pickup" -> {
                val value = first?.lowercase().orEmpty().replace(oldValue = "silk-touch", newValue = "silk_touch")
                setIfValid(value.takeIf { it in PICKUP_VALUES }) { data.pickup = it }
            }

            "particle" -> {
                val value = first?.run { lowercase().takeIf { it == "none" || animations[it] != null } }
                setIfValid(value) { data.particleAnim = if (it == "none") null else it }
            }

            in BOOLEAN_ATTRIBUTES -> {
                setIfValid(strictBoolean(first)) { BOOLEAN_ATTRIBUTES.getValue(attribute)(data, it) }
            }

            else -> {
                false
            }
        }
    }

    private fun delayRange(args: List<String>): Pair<Int, Int>? {
        val min = args.getOrNull(0)?.toIntOrNull()?.takeIf { it >= 0 }
        val max = args.getOrNull(1)?.toIntOrNull()?.takeIf { it >= 1 }

        return if (min != null && max != null && max >= min) min to max else null
    }

    private fun positiveInt(raw: String?): Int? = raw?.toIntOrNull()?.takeIf { it >= 1 }

    private fun strictBoolean(raw: String?): Boolean? = when (raw?.lowercase()) {
        "true" -> true
        "false" -> false
        else -> null
    }

    private inline fun <T : Any> setIfValid(value: T?, set: (T) -> Unit): Boolean {
        if (value != null) {
            set(value)
        }

        return value != null
    }

    fun tabComplete(attribute: String, valueIndex: Int): List<String> = when (attribute) {
        "mob" -> mobs.getMobs().map { it.id } + EntityType.entries.map { it.name.lowercase() }
        "delay" -> if (valueIndex == 0) listOf("200", "400", "800") else listOf("400", "800", "1600")
        "pickup" -> PICKUP_VALUES
        "particle" -> listOf("none") + animations.keys()
        "explosion-proof", "no-ai" -> listOf("true", "false")
        "stack-size" -> listOf("1", "8", "16", "64")
        else -> listOf("1", "4", "8", "16")
    }
}
