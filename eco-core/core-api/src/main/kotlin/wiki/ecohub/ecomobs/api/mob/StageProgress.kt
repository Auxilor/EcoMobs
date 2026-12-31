package wiki.ecohub.ecomobs.api.mob

import wiki.ecohub.ecomobs.api.stage.DamageStage

/** Where a spawned mob is in its damage stages. */
interface StageProgress {
    /** The current damage stage, or null if the mob does not use stages. */
    val damageStage: DamageStage?

    /** The 1-based position of the current damage stage. Zero if the mob does not use stages. */
    val damageStageNumber: Int

    /** Progress through the current damage stage, from 0 to 1. */
    val damageStageProgress: Double

    /** What is left of the current stage, in whatever its mode counts. Zero without stages. */
    val stageRemaining: Double
}
