package wiki.ecohub.ecomobs.spawners.service

import wiki.ecohub.config.Config
import wiki.ecohub.game.particle.Particles
import wiki.ecohub.modules.particles.animation.ParticleAnimations
import wiki.ecohub.modules.particles.animation.ParticleData

/** The particle animations placed spawners play, from `spawner-animations` in config.yml. */
class SpawnerAnimations(
    private val config: () -> Config
) {
    /** The animation shapes, set in the `animations` section of config.yml. */
    val shapes = ParticleAnimations { config().getSubsection("animations") }

    // Swapped whole on reload rather than cleared and refilled, so a spawner ticking on
    // another region can never read a half-built map.
    @Volatile
    private var animations: Map<String, ParticleData> = emptyMap()

    fun reload(config: Config) {
        shapes.reload()

        val loaded = mutableMapOf<String, ParticleData>()

        for (id in config.getSubsection("spawner-animations").getKeys(false)) {
            val section = config.getSubsection("spawner-animations.$id")
            val particle = Particles.lookup(section.getString("particle"))
            val animation = shapes[section.getString("type")]
                ?: shapes.spiral
            loaded[id] = ParticleData(particle, animation)
        }

        animations = loaded
    }

    operator fun get(id: String): ParticleData? = animations[id]

    /**
     * Whether [id] is set in the config. Unlike [get] this works before the first [reload], as
     * items that name an animation are looked up while the plugins are still loading.
     */
    operator fun contains(id: String): Boolean =
        id in config().getSubsection("spawner-animations").getKeys(false)

    fun keys(): Set<String> = animations.keys
}
