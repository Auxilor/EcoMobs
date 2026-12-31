package wiki.ecohub.ecomobs.commands

import wiki.ecohub.ecomobs.spawners.service.SPAWNER_ATTRIBUTES
import wiki.ecohub.ecomobs.spawners.service.SpawnerData
import wiki.ecohub.ecomobs.spawners.service.spawner
import org.bukkit.Material
import org.bukkit.command.CommandSender
import org.bukkit.inventory.ItemStack
import wiki.ecohub.core.command.CommandBuilder
import wiki.ecohub.core.command.CommandContext
import wiki.ecohub.game.entity.player.giveOrDrop
import wiki.ecohub.game.entity.runOwned
import wiki.ecohub.game.item.fast

private const val AMOUNT_ARG_COUNT = 3

private val spawnerAmountCompletions = listOf("1", "2", "3", "4", "5")

/**
 * `/ecomobs spawner give <player> <mob> [amount] [attribute values...]`.
 *
 * Gives on the recipient's region, as the console runs off it on Folia.
 */
internal fun CommandBuilder<CommandSender>.spawnerGiveCommand(services: CommandServices) = subcommand(
    name = "give",
    permission = "ecomobs.command.spawner.give"
) {
    executes {
        val recipient = player(0, "needs-player")
        val mobId = argument(1, "spawner-invalid-mob", "spawner-invalid-mob") { id ->
            id.takeIf { services.spawners.attributes.isValidMob(it) }
        }

        val amount = args.getOrNull(2)?.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val tail = args.drop(if (args.getOrNull(2)?.toIntOrNull() != null) 3 else 2)

        val item = ItemStack(Material.SPAWNER).fast()
        item.spawner.mob = mobId

        applyAttributes(services, item.spawner, tail)

        recipient.runOwned(services.plugin) {
            recipient.giveOrDrop(item.unwrap(), amount)
        }

        reply("spawner-give", "player" to recipient.name, "mob" to mobId)
    }

    completes {
        when (args.size) {
            1 -> playerNames()
            2 -> services.spawners.attributes.tabComplete("mob", 0)
            AMOUNT_ARG_COUNT -> spawnerAmountCompletions + permittedAttributes(sender)
            else -> attributeCompletions(services, sender, args.drop(attributeStart(args)))
        }
    }
}

/**
 * Stop the command with the lang.yml message [key] for [attribute] and its usage.
 */
internal fun CommandContext<*>.rejectAttribute(
    services: CommandServices,
    key: String,
    attribute: String
): Nothing = reject { recipient ->
    recipient.sendMessage(
        services.plugin.langYml.getMessage(key)
            .replace(oldValue = "%attribute%", newValue = attribute)
            .replace(oldValue = "%usage%", newValue = services.spawners.attributes.usage(attribute))
    )
}

private fun permittedAttributes(sender: CommandSender, used: Set<String> = emptySet()): List<String> =
    SPAWNER_ATTRIBUTES.filter {
        it != "mob" && it !in used && sender.hasPermission("ecomobs.command.spawner.modify.$it")
    }

private fun CommandContext<*>.applyAttributes(services: CommandServices, data: SpawnerData, tail: List<String>) {
    var index = 0
    while (index < tail.size) {
        val attribute = tail[index].lowercase()
        if (attribute == "mob" || attribute !in SPAWNER_ATTRIBUTES) {
            fail("invalid-command")
        }
        if (!sender.hasPermission("ecomobs.command.spawner.modify.$attribute")) {
            fail("no-permission")
        }

        val valueCount = services.spawners.attributes.valueCount(attribute)
        val values = tail.subList(fromIndex = index + 1, toIndex = (index + 1 + valueCount).coerceAtMost(tail.size))
        if (values.size < valueCount) {
            rejectAttribute(services, "spawner-missing-value", attribute)
        }
        if (!services.spawners.attributes.apply(data, attribute, values)) {
            rejectAttribute(services, "spawner-invalid-value", attribute)
        }

        index += 1 + valueCount
    }
}

// Completions for the attribute or value under the cursor, the last of [tail].
private fun attributeCompletions(services: CommandServices, sender: CommandSender, tail: List<String>): List<String> {
    val cursorIndex = tail.size - 1
    val usedAttributes = mutableSetOf<String>()

    var index = 0
    var completions: List<String>? = null
    while (completions == null && index <= cursorIndex) {
        val token = tail[index].lowercase()
        when {
            index == cursorIndex -> {
                completions = permittedAttributes(sender, usedAttributes)
            }
            token !in SPAWNER_ATTRIBUTES || token == "mob" -> {
                index++
            }
            else -> {
                val valueCount = services.spawners.attributes.valueCount(token)
                usedAttributes.add(token)
                if (index + valueCount >= cursorIndex) {
                    completions = services.spawners.attributes.tabComplete(token, cursorIndex - index - 1)
                }
                index += 1 + valueCount
            }
        }
    }

    return completions.orEmpty()
}

private fun attributeStart(args: List<String>): Int = if (args[2].toIntOrNull() != null) AMOUNT_ARG_COUNT else 2
