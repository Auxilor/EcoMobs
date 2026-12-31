package wiki.ecohub.ecomobs.api.mob

import wiki.ecohub.ecomobs.api.stage.DamageStage

/** A mob whose fight can be split into damage stages. */
interface StagedMob {
    /** The damage stages of the mob, in order. Empty if the mob does not use stages. */
    val damageStages: List<DamageStage>

    /** If the mob's fight is split into damage stages. */
    val usesDamageStages: Boolean
        get() = damageStages.isNotEmpty()
}
