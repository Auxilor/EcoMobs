package wiki.ecohub.ecomobs.stages.service

import wiki.ecohub.ecomobs.api.stage.DamageStage as DamageStageApi
import wiki.ecohub.rules.chain.Chain

/**
 * One phase of a staged fight.
 *
 * Everything about *how* the stage is drained lives in its [mode]; the stage itself only
 * knows how to announce that it started and ended.
 */
class DamageStage(
    val mode: DamageStageMode,
    val startEffects: Chain?,
    val endEffects: Chain?
) : DamageStageApi {
    override val modeId: String
        get() = mode.factory.id

    override val amount: Double
        get() = mode.amount
}
