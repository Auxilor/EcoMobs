package wiki.ecohub.ecomobs.stages.service

import wiki.ecohub.ecomobs.mobs.service.EcoMob
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Binds what feeds each damage stage other than damage.
 *
 * Bound per mob type, not per spawned mob: a mode that feeds on something other than
 * damage finds the mobs it applies to when the progress lands.
 */
class StageBindings {
    private val bound = CopyOnWriteArrayList<DamageStage>()

    fun bind(mobs: Collection<EcoMob>) {
        for (mob in mobs) {
            for (stage in mob.damageStages) {
                stage.mode.bind(mob, stage)
                bound += stage
            }
        }
    }

    fun unbindAll() {
        for (stage in bound) {
            stage.mode.unbind()
        }

        bound.clear()
    }
}
