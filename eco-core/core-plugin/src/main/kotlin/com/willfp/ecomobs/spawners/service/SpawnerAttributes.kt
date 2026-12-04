package com.willfp.ecomobs.spawners.service

import com.willfp.ecomobs.mobs.service.MobService
import org.bukkit.entity.EntityType

val PICKUP_VALUES = listOf("allow", "silk_touch", "deny")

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
        when (attribute) {
            "mob" -> {
                val mobId = args.getOrNull(0) ?: return false
                if (!isValidMob(mobId)) return false
                data.mob = mobId
            }
            "delay" -> {
                val min = args.getOrNull(0)?.toIntOrNull()
                val max = args.getOrNull(1)?.toIntOrNull()
                if (min == null || max == null || min < 0 || min > max) return false
                data.delayMin = min
                data.delayMax = max
            }
            "radius" -> {
                val value = args.getOrNull(0)?.toIntOrNull()?.takeIf { it >= 1 } ?: return false
                data.spawnRange = value
            }
            "player-radius" -> {
                val value = args.getOrNull(0)?.toIntOrNull()?.takeIf { it >= 1 } ?: return false
                data.playerRange = value
            }
            "count" -> {
                val value = args.getOrNull(0)?.toIntOrNull()?.takeIf { it >= 1 } ?: return false
                data.spawnCount = value
            }
            "max-nearby" -> {
                val value = args.getOrNull(0)?.toIntOrNull()?.takeIf { it >= 1 } ?: return false
                data.maxNearby = value
            }
            "pickup" -> {
                val raw = args.getOrNull(0)?.lowercase() ?: return false
                val value = if (raw == "silk-touch") "silk_touch" else raw
                if (value !in PICKUP_VALUES) return false
                data.pickup = value
            }
            "particle" -> {
                val value = args.getOrNull(0)?.lowercase() ?: return false
                if (value != "none" && animations[value] == null) return false
                data.particleAnim = if (value == "none") null else value
            }
            "explosion-proof" -> {
                val value = args.getOrNull(0)?.lowercase() ?: return false
                if (value != "true" && value != "false") return false
                data.explosionProof = value == "true"
            }
            "no-ai" -> {
                val value = args.getOrNull(0)?.lowercase() ?: return false
                if (value != "true" && value != "false") return false
                data.noAI = value == "true"
            }
            "stack-size" -> {
                val value = args.getOrNull(0)?.toIntOrNull()?.takeIf { it >= 1 } ?: return false
                data.stackSize = value
            }
            else -> return false
        }
        return true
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
