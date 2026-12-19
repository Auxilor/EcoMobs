package wiki.ecohub.ecomobs.commands

import wiki.ecohub.core.command.EcoCommand
import wiki.ecohub.core.command.command
import wiki.ecohub.core.command.reloadSubcommand
import wiki.ecohub.core.plugin.EcoPlugin

internal fun EcoPlugin.ecoMobsCommand(services: CommandServices): EcoCommand =
    command(name = "ecomobs", permission = "ecomobs.command.ecomobs") {
        reloadSubcommand("ecomobs.command.reload", "count" to { services.mobs.getMobs().size })
        spawnCommand(services)
        giveCommand(services)
        killAllCommand(services)
        subcommand(name = "spawner", permission = "ecomobs.command.spawner") {
            spawnerGiveCommand(services)
            spawnerModifyCommand(services)
        }
        subcommand(name = "schedule", permission = "ecomobs.command.schedule") {
            scheduleListCommand(services)
            scheduleResetCommand(services)
        }
    }
