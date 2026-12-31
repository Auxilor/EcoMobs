package wiki.ecohub.ecomobs.stages.service

import org.bukkit.entity.Player
import wiki.ecohub.rules.chain.Chain

/** Where a staged mob is in its fight. */
class DamageStageTracker(
    private val stages: List<DamageStage>,
    private val triggerEffects: (Chain, Player?) -> Unit,
    /**
     * Called with the stage that finished, the one now in progress (null once they have
     * all been used up), its 1-based position, and the player who ended the last one.
     */
    private val onStageChange: (DamageStage, DamageStage?, Int, Player?) -> Unit
) {
    var index = 0
        private set

    var remaining = stages.first().amount
        private set

    val isFinished: Boolean
        get() = index >= stages.size

    val stage: DamageStage
        get() = stages[index.coerceAtMost(stages.size - 1)]

    val stageNumber: Int
        get() = index.coerceAtMost(stages.size - 1) + 1

    val stageProgress: Double
        get() = if (isFinished) 1.0 else 1 - remaining / stage.amount

    val progress: Double
        get() = if (isFinished) 1.0 else (index + stageProgress) / stages.size

    /**
     * Resume from a previously saved position, without triggering any stage effects.
     */
    fun restore(index: Int, remaining: Double) {
        this.index = index.coerceIn(minimumValue = 0, maximumValue = stages.size)
        this.remaining = if (isFinished) 0.0 else remaining.coerceIn(minimumValue = 0.0, maximumValue = stage.amount)
    }

    fun start() {
        stages.first().startEffects?.let { triggerEffects(it, null) }
    }

    /**
     * Overflow is discarded so a stage never starts partly drained.
     *
     * Floored, so the overshoot from a large count can't be read back as a
     * negative amount remaining.
     */
    fun consume(amount: Double, player: Player?): Boolean {
        if (!isFinished) {
            remaining -= amount

            if (remaining <= 0) {
                advance(player)
            }
        }

        return isFinished
    }

    private fun advance(player: Player?) {
        val finished = stages[index]
        finished.endEffects?.let { triggerEffects(it, player) }
        index++

        if (isFinished) {
            remaining = 0.0
            onStageChange(finished, null, index + 1, player)
        } else {
            remaining = stages[index].amount
            onStageChange(finished, stages[index], index + 1, player)
            stages[index].startEffects?.let { triggerEffects(it, player) }
        }
    }
}
