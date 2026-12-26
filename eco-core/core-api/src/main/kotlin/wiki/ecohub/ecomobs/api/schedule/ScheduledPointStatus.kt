package wiki.ecohub.ecomobs.api.schedule

/**
 * Where a scheduled point is up to.
 *
 * [nextDue] is a millisecond timestamp; zero means a spawn is due now.
 */
data class ScheduledPointStatus(
    /**
     * How many mobs from this point are alive.
     */
    val alive: Int,
    /**
     * When the next spawn is due, as a millisecond timestamp. Zero means a spawn is due now.
     */
    val nextDue: Long
)
