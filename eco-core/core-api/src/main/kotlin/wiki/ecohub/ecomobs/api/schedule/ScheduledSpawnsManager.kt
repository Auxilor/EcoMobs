package wiki.ecohub.ecomobs.api.schedule

/** The mobs that spawn on a schedule, and where each of their points is up to. */
interface ScheduledSpawnsManager {
    /** The scheduled points of the mob with [mobId]. Empty if it does not spawn on a schedule. */
    fun getPoints(mobId: String): List<ScheduledPoint>

    /** The status of point [pointId] of the mob with [mobId], or null if there is no such point. */
    fun getStatus(mobId: String, pointId: String): ScheduledPointStatus?
}
