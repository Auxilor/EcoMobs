package wiki.ecohub.ecomobs.scheduled.service

import java.util.concurrent.TimeUnit
import wiki.ecohub.rules.condition.ConditionList

/**
 * The options for spawning a mob at fixed points on a timer.
 */
class ScheduledSpawn(
    val points: List<ScheduledPoint>,
    val interval: IntRange,
    val conditions: ConditionList,
    val broadcast: List<String>
) {
    /**
     * The epoch millisecond a spawn or death happening now should delay the next spawn until.
     */
    fun nextDue(): Long = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(interval.random().toLong())
}
