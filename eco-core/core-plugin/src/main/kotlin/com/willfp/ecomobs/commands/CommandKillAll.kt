package com.willfp.ecomobs.commands

import com.willfp.ecomobs.mob.EcoMobs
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
internal fun CommandBuilder<CommandSender>.killAllCommand() = subcommand(
    name = "killall",
    permission = "ecomobs.command.killall"
) {
    executes {
        val filter = args.firstOrNull()?.let { id -> EcoMobs.getByID(id.lowercase())?.id ?: fail("specify-mob") }

        var killed = 0

        for (ecoMob in EcoMobs.values()) {
            if (filter != null && ecoMob.id != filter) {
                continue
            }

            for (living in ecoMob.livingMobs.toList()) {
                living.entity.runOwned(plugin) {
                    living.despawn()
                }

                killed++
            }
        }

        reply("killed-mobs", "quantity" to killed)
    }

    completes {
        if (args.size == 1) EcoMobs.values().map { it.id } else emptyList()
    }
}
