package com.willfp.ecomobs.commands

import com.willfp.ecomobs.mob.EcoMobs
import com.willfp.ecomobs.plugin
import com.willfp.ecomobs.scheduled.ScheduledPoint
import com.willfp.ecomobs.scheduled.ScheduledSpawnState
import org.bukkit.command.CommandSender
import wiki.ecohub.core.command.CommandBuilder
import wiki.ecohub.ui.text.formatCompactDuration
import java.util.concurrent.TimeUnit

private const val POINTS_PER_PAGE = 10

internal fun CommandBuilder<CommandSender>.scheduleListCommand() = subcommand(
    name = "list",
    permission = "ecomobs.command.schedule.list"
) {
    executes {
        val mobArgument = args.getOrNull(0)?.takeIf { it.toIntOrNull() == null }
        val pageArgument = args.getOrNull(if (mobArgument == null) 0 else 1)

        val mobs = if (mobArgument == null) {
            EcoMobs.scheduled
        } else {
            val mob = EcoMobs[mobArgument.lowercase()]?.takeIf { it.scheduledSpawn != null }
                ?: fail("schedule-invalid-mob")

            listOf(mob)
        }

        val points = mobs.flatMap { it.scheduledSpawn?.points.orEmpty() }

        if (points.isEmpty()) {
            fail("schedule-none")
        }

        val pages = points.chunked(POINTS_PER_PAGE)
        val page = (pageArgument?.toIntOrNull() ?: 1).coerceIn(minimumValue = 1, maximumValue = pages.size)

        reply("schedule-list-header", "page" to page, "pages" to pages.size)

        for (point in pages[page - 1]) {
            val state = ScheduledSpawnState[point.key]

            replyWithoutPlaceholders(
                "schedule-status",
                "mob" to point.mobId,
                "point" to point.id,
                "alive" to state.mobs.size,
                "max" to point.maxAlive,
                "next" to nextSpawnText(point, state.nextDue)
            )
        }
    }

    completes {
        if (args.size == 1) EcoMobs.scheduled.map { it.id } else emptyList()
    }
}

private fun nextSpawnText(point: ScheduledPoint, nextDue: Long): String {
    val remaining = nextDue - System.currentTimeMillis()

    return when {
        point.world == null -> plugin.langYml.getFormattedString("messages.schedule-no-world")
        remaining <= 0 -> plugin.langYml.getFormattedString("messages.schedule-due")
        else -> plugin.langYml.getFormattedString("messages.schedule-next-in")
            .replace(
                oldValue = "%time%",
                newValue = formatCompactDuration(TimeUnit.MILLISECONDS.toSeconds(remaining) + 1, maxParts = 2)
            )
    }
}
