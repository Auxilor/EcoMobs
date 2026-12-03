package com.willfp.ecomobs.commands

import com.willfp.ecomobs.spawner.PlacedSpawners
import com.willfp.ecomobs.spawner.SpawnerAttributes
import com.willfp.ecomobs.spawner.applyVanillaSettings
import com.willfp.ecomobs.spawner.resolveEntityType
import com.willfp.ecomobs.spawner.spawner
import org.bukkit.Material
import org.bukkit.block.CreatureSpawner
import org.bukkit.command.CommandSender
import wiki.ecohub.core.command.CommandBuilder
import wiki.ecohub.core.command.CommandContext
import wiki.ecohub.game.item.fast

/**
 * `/ecomobs spawner modify <attribute> <values...>`: modifies a held spawner item if there is one,
 * otherwise the spawner being looked at.
 */
internal fun CommandBuilder<CommandSender>.spawnerModifyCommand() = playerSubcommand(
    name = "modify",
    permission = "ecomobs.command.spawner.modify"
) {
    executes {
        val attribute = args.firstOrNull()?.lowercase()?.takeIf { it in SpawnerAttributes.ATTRIBUTES }
            ?: fail("invalid-command")

        if (!sender.hasPermission("ecomobs.command.spawner.modify.$attribute")) {
            fail("no-permission")
        }

        val values = args.drop(1)

        if (values.size < SpawnerAttributes.valueCount(attribute)) {
            rejectAttribute("spawner-missing-value", attribute)
        }

        val held = sender.inventory.itemInMainHand.fast()

        if (held.spawner.isCustomSpawner) {
            if (!SpawnerAttributes.apply(held.spawner, attribute, values)) {
                rejectValue(attribute)
            }

            sender.updateInventory()
        } else {
            val state = sender.getTargetBlockExact(5)?.takeIf { it.type == Material.SPAWNER }?.state as? CreatureSpawner
                ?: fail("spawner-no-target")

            if (!SpawnerAttributes.apply(state.spawner, attribute, values)) {
                rejectValue(attribute)
            }

            state.applyVanillaSettings()
            state.spawner.mob?.let { mobId ->
                resolveEntityType(mobId)?.let { state.spawnedType = it }
            }
            state.update()

            PlacedSpawners.sync(state)
        }

        reply("spawner-modified", "attribute" to attribute, "value" to values.joinToString(" "))
    }

    completes {
        when (args.size) {
            1 -> SpawnerAttributes.ATTRIBUTES.filter { sender.hasPermission("ecomobs.command.spawner.modify.$it") }
            2 -> SpawnerAttributes.tabComplete(args[0].lowercase(), 0)
            3 -> if (args[0].lowercase() == "delay") SpawnerAttributes.tabComplete("delay", 1) else emptyList()
            else -> emptyList()
        }
    }
}

private fun CommandContext<*>.rejectValue(attribute: String): Nothing =
    if (attribute == "mob") {
        fail("spawner-invalid-mob")
    } else {
        rejectAttribute("spawner-invalid-value", attribute)
    }
