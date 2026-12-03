package com.willfp.ecomobs.commands

import com.willfp.ecomobs.mob.EcoMobs
import com.willfp.ecomobs.mob.impl.discard
import com.willfp.ecomobs.scheduled.ScheduledSpawnState
import org.bukkit.Bukkit
import org.bukkit.command.CommandSender
import org.bukkit.entity.Entity
import wiki.ecohub.core.command.CommandBuilder
import wiki.ecohub.core.plugin.startup.Prerequisite
import wiki.ecohub.game.entity.runOwned
import java.util.UUID

internal fun CommandBuilder<CommandSender>.scheduleResetCommand() = subcommand(
    name = "reset",
    permission = "ecomobs.command.schedule.reset"
) {
    executes {
        val mob = args.getOrNull(0)?.let { EcoMobs[it.lowercase()] } ?: fail("schedule-invalid-mob")
        val scheduledSpawn = mob.scheduledSpawn ?: fail("schedule-invalid-mob")

        val points = when (val pointId = args.getOrNull(1)?.lowercase()) {
            null -> emptyList()
            "all" -> scheduledSpawn.points
            else -> scheduledSpawn.points.filter { it.id == pointId }
        }

        if (points.isEmpty()) {
            fail("schedule-invalid-point")
        }

        for (point in points) {
            for (uuid in ScheduledSpawnState.reset(point.key)) {
                val entity = mob.getLivingMob(uuid)?.entity ?: findUntrackedEntity(uuid) ?: continue

                entity.runOwned(plugin) {
                    mob.getLivingMob(uuid)?.discard() ?: entity.remove()
                    ScheduledSpawnState.forgetRetired(point.key, uuid)
                }
            }
        }

        reply("schedule-reset", "quantity" to points.size)
    }

    completes {
        when (args.size) {
            1 -> EcoMobs.scheduled.map { it.id }
            2 -> EcoMobs[args[0].lowercase()]?.scheduledSpawn?.points.orEmpty().map { it.id } + "all"
            else -> emptyList()
        }
    }
}

private fun findUntrackedEntity(uuid: UUID): Entity? =
    if (Prerequisite.HAS_FOLIA.isMet) null else Bukkit.getEntity(uuid)
