package com.willfp.ecomobs.scheduled.service

import com.willfp.ecomobs.api.schedule.ScheduledPointStatus
import com.willfp.ecomobs.api.schedule.ScheduledSpawnsManager
import com.willfp.ecomobs.mobs.service.MobService
import com.willfp.ecomobs.api.schedule.ScheduledPoint as ScheduledPointApi

/** Scheduled spawning, as the API sees it. */
class ScheduledSpawnService(
    private val mobs: MobService,
    private val state: ScheduledSpawnState
) : ScheduledSpawnsManager {
    override fun getPoints(mobId: String): List<ScheduledPointApi> =
        points(mobId).map { it.toApi() }

    override fun getStatus(mobId: String, pointId: String): ScheduledPointStatus? {
        val point = points(mobId).firstOrNull { it.id == pointId } ?: return null
        val pointState = state[point.key]

        return ScheduledPointStatus(alive = pointState.mobs.size, nextDue = pointState.nextDue)
    }

    private fun points(mobId: String): List<ScheduledPoint> =
        mobs.getMob(mobId)?.scheduledSpawn?.points.orEmpty()
}
