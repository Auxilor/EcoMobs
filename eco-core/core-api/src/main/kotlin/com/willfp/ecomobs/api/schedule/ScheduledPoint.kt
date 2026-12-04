package com.willfp.ecomobs.api.schedule

/** A place a mob spawns on a schedule, as set in the mob's config. */
data class ScheduledPoint(
    val id: String,
    val world: String,
    val x: Double,
    val y: Double,
    val z: Double,
    val maxAlive: Int
)
