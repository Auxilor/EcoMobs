package com.willfp.ecomobs.commands

import com.willfp.ecomobs.mob.EcoMobs
import org.bukkit.command.CommandSender
import wiki.ecohub.core.command.CommandBuilder
import wiki.ecohub.core.command.itemAmountCompletions
import wiki.ecohub.game.entity.player.giveOrDrop
import wiki.ecohub.game.entity.runOwned

/**
 * Gives on the recipient's region, as the console runs off it on Folia.
 */
internal fun CommandBuilder<CommandSender>.giveCommand() = subcommand(
    name = "give",
    permission = "ecomobs.command.give"
) {
    executes {
        val recipient = player(0, "needs-player")
        val mob = argument(1, "specify-mob", "specify-mob") { EcoMobs[it] }
        val egg = mob.spawnEgg ?: fail("specify-mob")
        val amount = intOrDefault(2, 1)

        replyWithoutPlaceholders("gave-egg", "mob" to mob.id, "player" to recipient.name)

        recipient.runOwned(plugin) {
            recipient.giveOrDrop(egg.item.item, amount)
        }
    }

    completes {
        when (args.size) {
            1 -> playerNames()
            2 -> EcoMobs.values().filter { it.spawnEgg != null }.map { it.id }
            3 -> itemAmountCompletions
            else -> emptyList()
        }
    }
}
