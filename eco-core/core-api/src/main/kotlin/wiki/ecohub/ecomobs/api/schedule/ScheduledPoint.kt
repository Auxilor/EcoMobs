package wiki.ecohub.ecomobs.api.schedule

/** A place a mob spawns on a schedule, as set in the mob's config. */
data class ScheduledPoint(
    /**
     * The point's ID, unique within the mob.
     */
    val id: String,
    /**
     * The name of the world the point is in.
     */
    val world: String,
    /**
     * The X coordinate.
     */
    val x: Double,
    /**
     * The Y coordinate.
     */
    val y: Double,
    /**
     * The Z coordinate.
     */
    val z: Double,
    /**
     * The most mobs from this point that can be alive at once.
     */
    val maxAlive: Int
)
