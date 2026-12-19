package wiki.ecohub.ecomobs.commands

import wiki.ecohub.ecomobs.spawners.service.SPAWNER_ATTRIBUTES
import wiki.ecohub.ecomobs.spawners.service.applyVanillaSettings
import wiki.ecohub.ecomobs.spawners.service.spawner
import org.bukkit.Material
import org.bukkit.block.CreatureSpawner
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import wiki.ecohub.core.command.CommandBuilder
import wiki.ecohub.core.command.CommandContext
import wiki.ecohub.game.item.fast

private const val DELAY_MAX_ARG_COUNT = 3

private const val TARGET_RANGE_BLOCKS = 5

/**
 * `/ecomobs spawner modify <attribute> <values...>`: modifies a held spawner item if there is one,
 * otherwise the spawner being looked at.
 */
internal fun CommandBuilder<CommandSender>.spawnerModifyCommand(services: CommandServices) = playerSubcommand(
    name = "modify",
    permission = "ecomobs.command.spawner.modify"
) {
    executes {
        val attribute = permittedAttribute()
        val values = args.drop(1)

        if (values.size < services.spawners.attributes.valueCount(attribute)) {
            rejectAttribute(services, "spawner-missing-value", attribute)
        }

        if (!modifyHeldSpawnerItem(services, attribute, values)) {
            modifyTarget(services, attribute, values)
        }

        reply("spawner-modified", "attribute" to attribute, "value" to values.joinToString(" "))
    }

    completes {
        when (args.size) {
            1 -> SPAWNER_ATTRIBUTES.filter { sender.hasPermission("ecomobs.command.spawner.modify.$it") }
            2 -> services.spawners.attributes.tabComplete(args[0].lowercase(), 0)
            DELAY_MAX_ARG_COUNT -> delayCompletions(services, args[0])
            else -> emptyList()
        }
    }
}

private fun CommandContext<Player>.permittedAttribute(): String {
    val attribute = args.firstOrNull()?.lowercase()

    if (attribute == null || attribute !in SPAWNER_ATTRIBUTES) {
        fail("invalid-command")
    }

    if (!sender.hasPermission("ecomobs.command.spawner.modify.$attribute")) {
        fail("no-permission")
    }

    return attribute
}

private fun delayCompletions(services: CommandServices, attribute: String): List<String> =
    if (attribute.lowercase() == "delay") services.spawners.attributes.tabComplete("delay", 1) else emptyList()

private fun CommandContext<Player>.modifyHeldSpawnerItem(
    services: CommandServices,
    attribute: String,
    values: List<String>
): Boolean {
    val held = sender.inventory.itemInMainHand.fast()

    if (held.spawner.isCustomSpawner) {
        if (!services.spawners.attributes.apply(held.spawner, attribute, values)) {
            rejectValue(services, attribute)
        }

        sender.updateInventory()
    }

    return held.spawner.isCustomSpawner
}

private fun CommandContext<Player>.modifyTarget(
    services: CommandServices,
    attribute: String,
    values: List<String>
) {
    val block = sender.getTargetBlockExact(TARGET_RANGE_BLOCKS)?.takeIf { it.type == Material.SPAWNER }
    val state = block?.state as? CreatureSpawner ?: fail("spawner-no-target")

    if (!services.spawners.attributes.apply(state.spawner, attribute, values)) {
        rejectValue(services, attribute)
    }

    state.applyVanillaSettings(services.spawners.vanillaDefaults)
    val spawnedType = state.spawner.mob?.let { services.spawners.spawning.resolveEntityType(it) }
    if (spawnedType != null) {
        state.spawnedType = spawnedType
    }
    state.update()

    services.spawners.placed.sync(state)
}

private fun CommandContext<*>.rejectValue(services: CommandServices, attribute: String): Nothing =
    if (attribute == "mob") {
        fail("spawner-invalid-mob")
    } else {
        rejectAttribute(services, "spawner-invalid-value", attribute)
    }
