package wiki.ecohub.ecomobs.commands

import org.bukkit.command.CommandSender
import wiki.ecohub.core.command.CommandBuilder
import wiki.ecohub.game.entity.runOwned

/**
 * Kills every mob of ours, or only those of the mob given.
 *
 * Walked over what EcoMobs tracks rather than over world.entities: no thread owns every region,
 * so there is no thread that can iterate a whole world. Mobs loaded before the plugin enabled are
 * picked up by ChunkHandler, so a loaded mob of ours is a tracked mob of ours.
 */
internal fun CommandBuilder<CommandSender>.killAllCommand(services: CommandServices) = subcommand(
    name = "killall",
    permission = "ecomobs.command.killall"
) {
    executes {
        val filter = args.firstOrNull()?.let { id -> services.mobs.getMob(id.lowercase())?.id ?: fail("specify-mob") }

        reply("killed-mobs", "quantity" to killMobs(services, filter))
    }

    completes {
        if (args.size == 1) services.mobs.getMobs().map { it.id } else emptyList()
    }
}

private fun killMobs(services: CommandServices, filter: String?): Int {
    var killed = 0

    for (ecoMob in services.mobs.getMobs().filter { filter == null || it.id == filter }) {
        for (living in ecoMob.livingMobs.toList()) {
            living.entity.runOwned(services.plugin) {
                living.despawn()
            }

            killed++
        }
    }

    return killed
}
