package wiki.ecohub.ecomobs.commands

import wiki.ecohub.ecomobs.mobs.service.EcoMob
import wiki.ecohub.ecomobs.scheduled.service.ScheduledPoint
import wiki.ecohub.ecomobs.scheduled.service.ScheduledSpawn
import java.util.UUID
import org.bukkit.Bukkit
import org.bukkit.command.CommandSender
import org.bukkit.entity.Entity
import wiki.ecohub.core.command.CommandBuilder
import wiki.ecohub.core.plugin.startup.Prerequisite
import wiki.ecohub.game.entity.runOwned

internal fun CommandBuilder<CommandSender>.scheduleResetCommand(services: CommandServices) = subcommand(
    name = "reset",
    permission = "ecomobs.command.schedule.reset"
) {
    executes {
        val mob = args.getOrNull(0)?.let { services.mobs.getMob(it.lowercase()) } ?: fail("schedule-invalid-mob")
        val scheduledSpawn = mob.scheduledSpawn ?: fail("schedule-invalid-mob")

        val points = pointsFor(scheduledSpawn, args.getOrNull(1)?.lowercase())

        if (points.isEmpty()) {
            fail("schedule-invalid-point")
        }

        for (point in points) {
            resetPoint(services, mob, point)
        }

        reply("schedule-reset", "quantity" to points.size)
    }

    completes {
        when (args.size) {
            1 -> services.mobs.scheduled().map { it.id }
            2 -> pointCompletions(services, args[0])
            else -> emptyList()
        }
    }
}

private fun pointsFor(scheduledSpawn: ScheduledSpawn, pointId: String?): List<ScheduledPoint> = when (pointId) {
    null -> emptyList()
    "all" -> scheduledSpawn.points
    else -> scheduledSpawn.points.filter { it.id == pointId }
}

private fun resetPoint(services: CommandServices, mob: EcoMob, point: ScheduledPoint) {
    for (uuid in services.schedules.reset(point.key)) {
        val entity = mob.getLivingMob(uuid)?.entity ?: findUntrackedEntity(uuid) ?: continue

        entity.runOwned(services.plugin) {
            mob.getLivingMob(uuid)?.discard() ?: entity.remove()
            services.schedules.forgetRetired(point.key, uuid)
        }
    }
}

private fun pointCompletions(services: CommandServices, mobId: String): List<String> {
    val scheduledSpawn = services.mobs.getMob(mobId.lowercase())?.scheduledSpawn
    val points = scheduledSpawn?.points.orEmpty()

    return points.map { it.id } + "all"
}

private fun findUntrackedEntity(uuid: UUID): Entity? =
    if (Prerequisite.HAS_FOLIA.isMet) null else Bukkit.getEntity(uuid)
