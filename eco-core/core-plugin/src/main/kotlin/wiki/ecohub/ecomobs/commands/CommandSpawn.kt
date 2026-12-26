package wiki.ecohub.ecomobs.commands

import wiki.ecohub.ecomobs.api.mob.SpawnReason
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import wiki.ecohub.core.command.CommandBuilder
import wiki.ecohub.core.command.CommandContext

private const val LAST_COORD_ARG_COUNT = 4
private const val WORLD_ARG_COUNT = 5
private const val QUANTITY_ARG_COUNT = 6

private const val Z_INDEX = 3

private const val WORLD_INDEX = 4

private const val QUANTITY_INDEX = 5

private val relativeCompletions = listOf("~")

private val quantityCompletions = listOf("1", "5", "10", "25", "50")

/**
 * `/ecomobs spawn <mob> [x y z] [world] [quantity]`.
 *
 * A player whose x starts with `~` has all three coordinates read as offsets from where they
 * stand, with anything that is not a number read as no offset.
 */
internal fun CommandBuilder<CommandSender>.spawnCommand(services: CommandServices) = subcommand(
    name = "spawn",
    permission = "ecomobs.command.spawn"
) {
    executes {
        val mob = argument(0, "specify-mob", "specify-mob") { services.mobs.getMob(it.lowercase()) }
        val player = sender as? Player

        val location = spawnLocation(player)

        location.world = if (args.size > WORLD_INDEX) Bukkit.getWorld(args[WORLD_INDEX]) else player?.world

        if (location.world == null) {
            fail("invalid-world")
        }

        val quantity = intOrDefault(index = QUANTITY_INDEX, default = 1).coerceAtLeast(1)
        val spawned = (1..quantity).mapNotNull { mob.spawn(location, SpawnReason.COMMAND) }

        spawned.lastOrNull()?.let { last ->
            reply("spawned", "mob" to last.displayName, "quantity" to spawned.size)
        }
    }

    completes {
        when (args.size) {
            1 -> services.mobs.getMobs().map { it.id }
            in 2..LAST_COORD_ARG_COUNT -> relativeCompletions
            WORLD_ARG_COUNT -> Bukkit.getWorlds().map { it.name }
            QUANTITY_ARG_COUNT -> quantityCompletions
            else -> emptyList()
        }
    }
}

private fun CommandContext<*>.spawnLocation(player: Player?): Location = when {
    args.size <= Z_INDEX -> player?.location ?: fail("invalid-location")
    args[1].startsWith("~") && player != null -> relativeLocation(player.location)
    else -> Location(null, coordinate(1), coordinate(2), coordinate(Z_INDEX))
}

private fun CommandContext<*>.relativeLocation(origin: Location): Location =
    Location(null, offset(origin.x, args[1]), offset(origin.y, args[2]), offset(origin.z, args[Z_INDEX]))

private fun CommandContext<*>.coordinate(index: Int): Double =
    args[index].toDoubleOrNull() ?: fail("invalid-location")

private fun offset(base: Double, text: String): Double =
    base + (text.replace(oldValue = "~", newValue = "").toDoubleOrNull() ?: 0.0)
