package com.willfp.ecomobs.commands

import com.willfp.ecomobs.mob.EcoMobs
import com.willfp.ecomobs.mob.SpawnReason
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import wiki.ecohub.core.command.CommandBuilder

private val relativeCompletions = listOf("~")

private val quantityCompletions = listOf("1", "5", "10", "25", "50")

/**
 * `/ecomobs spawn <mob> [x y z] [world] [quantity]`.
 *
 * A player whose x starts with `~` has all three coordinates read as offsets from where they
 * stand, with anything that is not a number read as no offset.
 */
internal fun CommandBuilder<CommandSender>.spawnCommand() = subcommand(
    name = "spawn",
    permission = "ecomobs.command.spawn"
) {
    executes {
        val mob = argument(0, "specify-mob", "specify-mob") { EcoMobs.getByID(it.lowercase()) }
        val player = sender as? Player

        val location = if (args.size >= 4) {
            if (args[1].startsWith("~") && player != null) {
                val origin = player.location

                Location(
                    null,
                    offset(origin.x, args[1]),
                    offset(origin.y, args[2]),
                    offset(origin.z, args[3])
                )
            } else {
                Location(
                    null,
                    args[1].toDoubleOrNull() ?: fail("invalid-location"),
                    args[2].toDoubleOrNull() ?: fail("invalid-location"),
                    args[3].toDoubleOrNull() ?: fail("invalid-location")
                )
            }
        } else {
            player?.location ?: fail("invalid-location")
        }

        location.world = if (args.size >= 5) Bukkit.getWorld(args[4]) else player?.world

        if (location.world == null) {
            fail("invalid-world")
        }

        val quantity = intOrDefault(5, 1).coerceAtLeast(1)

        var spawned = 0
        var displayName = ""
        repeat(quantity) {
            val living = mob.spawn(location, SpawnReason.COMMAND)
            if (living != null) {
                spawned++
                displayName = living.displayName
            }
        }

        if (spawned > 0) {
            reply("spawned", "mob" to displayName, "quantity" to spawned)
        }
    }

    completes {
        when (args.size) {
            1 -> EcoMobs.values().map { it.id }
            2, 3, 4 -> relativeCompletions
            5 -> Bukkit.getWorlds().map { it.name }
            6 -> quantityCompletions
            else -> emptyList()
        }
    }
}

private fun offset(base: Double, text: String): Double =
    base + (text.replace("~", "").toDoubleOrNull() ?: 0.0)
