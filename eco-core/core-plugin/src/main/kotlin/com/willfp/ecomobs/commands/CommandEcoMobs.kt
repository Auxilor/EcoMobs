package com.willfp.ecomobs.commands

import com.willfp.ecomobs.mob.EcoMobs
import com.willfp.ecomobs.plugin
import wiki.ecohub.core.command.EcoCommand
import wiki.ecohub.core.command.command
import wiki.ecohub.core.command.reloadSubcommand

internal fun ecoMobsCommand(): EcoCommand =
    plugin.command(name = "ecomobs", permission = "ecomobs.command.ecomobs") {
        reloadSubcommand("ecomobs.command.reload", "count" to { EcoMobs.values().size })
        spawnCommand()
        giveCommand()
        killAllCommand()
        subcommand(name = "spawner", permission = "ecomobs.command.spawner") {
            spawnerGiveCommand()
            spawnerModifyCommand()
        }
        subcommand(name = "schedule", permission = "ecomobs.command.schedule") {
            scheduleListCommand()
            scheduleResetCommand()
        }
    }
