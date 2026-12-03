package com.willfp.ecomobs.spawner

import com.willfp.ecomobs.plugin
import wiki.ecohub.modules.particles.ParticleAnimations

/**
 * The particle animations spawners play, set in the `animations` section of config.yml.
 */
val spawnerParticleAnimations by lazy {
    ParticleAnimations { plugin.configYml.getSubsection("animations") }
}
