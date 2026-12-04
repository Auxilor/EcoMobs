package com.willfp.ecomobs.api.schedule

/**
 * Where a scheduled point is up to.
 *
 * [nextDue] is a millisecond timestamp; zero means a spawn is due now.
 */
data class ScheduledPointStatus(
    val alive: Int,
    val nextDue: Long
)
