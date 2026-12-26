package wiki.ecohub.ecomobs.commands

import org.bukkit.command.CommandSender
import wiki.ecohub.core.command.CommandBuilder
import wiki.ecohub.core.command.itemAmountCompletions
import wiki.ecohub.game.entity.player.giveOrDrop
import wiki.ecohub.game.entity.runOwned

private const val AMOUNT_ARG_COUNT = 3

/**
 * Gives on the recipient's region, as the console runs off it on Folia.
 */
internal fun CommandBuilder<CommandSender>.giveCommand(services: CommandServices) = subcommand(
    name = "give",
    permission = "ecomobs.command.give"
) {
    executes {
        val recipient = player(0, "needs-player")
        val mob = argument(1, "specify-mob", "specify-mob") { services.mobs.getMob(it) }
        val egg = mob.spawnEggItem ?: fail("specify-mob")
        val amount = intOrDefault(index = 2, default = 1)

        replyWithoutPlaceholders("gave-egg", "mob" to mob.id, "player" to recipient.name)

        recipient.runOwned(services.plugin) {
            recipient.giveOrDrop(egg, amount)
        }
    }

    completes {
        when (args.size) {
            1 -> playerNames()
            2 -> services.mobs.getMobs().filter { it.spawnEgg != null }.map { it.id }
            AMOUNT_ARG_COUNT -> itemAmountCompletions
            else -> emptyList()
        }
    }
}
