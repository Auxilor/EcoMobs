package com.willfp.ecomobs.spawner

import com.willfp.ecomobs.plugin
import wiki.ecohub.game.particle.Particles
import wiki.ecohub.modules.particles.ParticleData

object SpawnerAnimations {
    // Swapped whole on reload rather than cleared and refilled, so a spawner ticking on
    // another region can never read a half-built map.
    @Volatile
    private var animations: Map<String, ParticleData> = emptyMap()

    fun reload() {
        spawnerParticleAnimations.reload()

        val loaded = mutableMapOf<String, ParticleData>()

        for (id in plugin.configYml.getSubsection("spawner-animations").getKeys(false)) {
            val section = plugin.configYml.getSubsection("spawner-animations.$id")
            val particle = Particles.lookup(section.getString("particle"))
            val animation = spawnerParticleAnimations[section.getString("type")]
                ?: spawnerParticleAnimations.spiral
            loaded[id] = ParticleData(particle, animation)
        }

        animations = loaded
    }

    operator fun get(id: String): ParticleData? = animations[id]

    fun keys(): Set<String> = animations.keys
}
