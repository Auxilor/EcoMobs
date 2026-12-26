package wiki.ecohub.ecomobs.commands

import wiki.ecohub.ecomobs.mobs.service.EcoMob
import wiki.ecohub.ecomobs.scheduled.service.ScheduledPoint
import java.util.concurrent.TimeUnit
import org.bukkit.command.CommandSender
import wiki.ecohub.core.command.CommandBuilder
import wiki.ecohub.core.command.CommandContext
import wiki.ecohub.ui.text.formatCompactDuration

private const val POINTS_PER_PAGE = 10

internal fun CommandBuilder<CommandSender>.scheduleListCommand(services: CommandServices) = subcommand(
    name = "list",
    permission = "ecomobs.command.schedule.list"
) {
    executes {
        val mobArgument = args.getOrNull(0)?.takeIf { it.toIntOrNull() == null }
        val pageArgument = args.getOrNull(if (mobArgument == null) 0 else 1)

        val points = scheduledMobs(services, mobArgument).flatMap { it.scheduledSpawn?.points.orEmpty() }

        if (points.isEmpty()) {
            fail("schedule-none")
        }

        val pages = points.chunked(POINTS_PER_PAGE)
        val page = (pageArgument?.toIntOrNull() ?: 1).coerceIn(minimumValue = 1, maximumValue = pages.size)

        reply("schedule-list-header", "page" to page, "pages" to pages.size)

        for (point in pages[page - 1]) {
            replyStatus(services, point)
        }
    }

    completes {
        if (args.size == 1) services.mobs.scheduled().map { it.id } else emptyList()
    }
}

private fun CommandContext<*>.scheduledMobs(services: CommandServices, mobArgument: String?): List<EcoMob> =
    if (mobArgument == null) {
        services.mobs.scheduled()
    } else {
        listOf(
            services.mobs.getMob(mobArgument.lowercase())?.takeIf { it.scheduledSpawn != null }
                ?: fail("schedule-invalid-mob")
        )
    }

private fun CommandContext<*>.replyStatus(services: CommandServices, point: ScheduledPoint) {
    val state = services.schedules[point.key]

    replyWithoutPlaceholders(
        "schedule-status",
        "mob" to point.mobId,
        "point" to point.id,
        "alive" to state.mobs.size,
        "max" to point.maxAlive,
        "next" to nextSpawnText(services, point, state.nextDue)
    )
}

private fun nextSpawnText(services: CommandServices, point: ScheduledPoint, nextDue: Long): String {
    val remaining = nextDue - System.currentTimeMillis()

    return when {
        point.world == null -> services.plugin.langYml.getFormattedString("messages.schedule-no-world")
        remaining <= 0 -> services.plugin.langYml.getFormattedString("messages.schedule-due")
        else -> services.plugin.langYml.getFormattedString("messages.schedule-next-in")
            .replace(
                oldValue = "%time%",
                newValue = formatCompactDuration(TimeUnit.MILLISECONDS.toSeconds(remaining) + 1, maxParts = 2)
            )
    }
}
