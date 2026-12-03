package com.willfp.ecomobs.commands

import com.willfp.ecomobs.spawner.SpawnerAttributes
import com.willfp.ecomobs.spawner.spawner
import org.bukkit.Material
import org.bukkit.command.CommandSender
import org.bukkit.inventory.ItemStack
import wiki.ecohub.core.command.CommandBuilder
import wiki.ecohub.core.command.CommandContext
import wiki.ecohub.game.entity.player.giveOrDrop
import wiki.ecohub.game.entity.runOwned
import wiki.ecohub.game.item.fast

private val spawnerAmountCompletions = listOf("1", "2", "3", "4", "5")

/**
 * `/ecomobs spawner give <player> <mob> [amount] [attribute values...]`.
 *
 * Gives on the recipient's region, as the console runs off it on Folia.
 */
internal fun CommandBuilder<CommandSender>.spawnerGiveCommand() = subcommand(
    name = "give",
    permission = "ecomobs.command.spawner.give"
) {
    executes {
        val recipient = player(0, "needs-player")
        val mobId = argument(1, "spawner-invalid-mob", "spawner-invalid-mob") { id ->
            id.takeIf { SpawnerAttributes.isValidMob(it) }
        }

        val amount = args.getOrNull(2)?.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val tail = args.drop(if (args.getOrNull(2)?.toIntOrNull() != null) 3 else 2)

        val item = ItemStack(Material.SPAWNER).fast()
        item.spawner.mob = mobId

        var index = 0
        while (index < tail.size) {
            val attribute = tail[index].lowercase()
            if (attribute == "mob" || attribute !in SpawnerAttributes.ATTRIBUTES) {
                fail("invalid-command")
            }
            if (!sender.hasPermission("ecomobs.command.spawner.modify.$attribute")) {
                fail("no-permission")
            }

            val valueCount = SpawnerAttributes.valueCount(attribute)
            val values = tail.subList(index + 1, minOf(index + 1 + valueCount, tail.size))
            if (values.size < valueCount) {
                rejectAttribute("spawner-missing-value", attribute)
            }
            if (!SpawnerAttributes.apply(item.spawner, attribute, values)) {
                rejectAttribute("spawner-invalid-value", attribute)
            }

            index += 1 + valueCount
        }

        recipient.runOwned(plugin) {
            recipient.giveOrDrop(item.unwrap(), amount)
        }

        reply("spawner-give", "player" to recipient.name, "mob" to mobId)
    }

    completes {
        when (args.size) {
            1 -> playerNames()
            2 -> SpawnerAttributes.tabComplete("mob", 0)
            3 -> spawnerAmountCompletions + permittedAttributes(sender)
            else -> attributeCompletions(sender, args.drop(if (args[2].toIntOrNull() != null) 3 else 2))
        }
    }
}

/**
 * Stop the command with the lang.yml message [key] for [attribute] and its usage.
 */
internal fun CommandContext<*>.rejectAttribute(key: String, attribute: String): Nothing = reject {
    it.sendMessage(
        plugin.langYml.getMessage(key)
            .replace("%attribute%", attribute)
            .replace("%usage%", SpawnerAttributes.usage(attribute))
    )
}

private fun permittedAttributes(sender: CommandSender, used: Set<String> = emptySet()): List<String> =
    SpawnerAttributes.ATTRIBUTES.filter {
        it != "mob" && it !in used && sender.hasPermission("ecomobs.command.spawner.modify.$it")
    }

/**
 * Completions for the attribute or value under the cursor, the last of [tail].
 */
private fun attributeCompletions(sender: CommandSender, tail: List<String>): List<String> {
    val cursorIndex = tail.size - 1
    val usedAttributes = mutableSetOf<String>()

    var index = 0
    while (index <= cursorIndex) {
        val token = tail[index].lowercase()
        if (index == cursorIndex) {
            return permittedAttributes(sender, usedAttributes)
        }
        if (token !in SpawnerAttributes.ATTRIBUTES || token == "mob") {
            index++
            continue
        }

        val valueCount = SpawnerAttributes.valueCount(token)
        usedAttributes.add(token)
        if (index + valueCount >= cursorIndex) {
            return SpawnerAttributes.tabComplete(token, cursorIndex - index - 1)
        }

        index += 1 + valueCount
    }

    return emptyList()
}
