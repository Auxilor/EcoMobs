package wiki.ecohub.ecomobs.spawners.service

import wiki.ecohub.game.particle.EmptyParticle
import wiki.ecohub.game.particle.SpawnableParticle

/**
 * A puff of [particle] shown on a spawner at the end of a spawn cycle, so a player can
 * tell what the spawner did - spawned, was held up, or is switched off.
 */
class CycleParticles(
    val particle: SpawnableParticle,
    val amount: Int
) {
    companion object {
        /**
         * Shows nothing, for a puff that is turned off.
         */
        val NONE = CycleParticles(EmptyParticle(), 0)
    }
}
