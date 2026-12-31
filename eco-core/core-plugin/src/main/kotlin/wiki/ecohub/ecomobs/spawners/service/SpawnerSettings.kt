package wiki.ecohub.ecomobs.spawners.service

import java.util.logging.Logger
import org.bukkit.World
import org.bukkit.entity.EntityType
import wiki.ecohub.config.Config
import wiki.ecohub.game.particle.Particles

/**
 * The spawner settings, cached so the hot loop doesn't re-read the config every tick.
 *
 * EcoMobs ticks every spawner itself, so the requirements the server used to apply are
 * applied here instead. Each check is a toggle, and the defaults are what vanilla does,
 * so a server that never touches them keeps vanilla spawners.
 *
 * `warnAboutLegacyKeys`: The two keys that used to pick between the vanilla and EcoMobs spawner loops.
 *
 * Configs are only ever added to, so a server that has run an older version still
 * has them sitting there doing nothing. Said out loud rather than quietly mapped
 * onto the new checks, as `mode: ecomobs` meant a set of them the defaults don't.
 */
class SpawnerSettings(
    private val logger: Logger
) {
    /** The defaults vanilla spawners tick with, from `spawners.vanilla-spawners`. */
    val vanilla = VanillaSpawnerDefaults()

    @Volatile
    var tickRate = 5L
        private set

    /**
     * Whether a mob needs room where it would spawn. Vanilla requires this.
     */
    @Volatile
    var checkSpawnSpace = true
        private set

    /**
     * Whether a mob needs solid ground under it. Vanilla spawners do not require this:
     * they drop the surface rule that natural spawning has, so mobs can appear mid-air.
     */
    @Volatile
    var requireSolidGround = false
        private set

    /**
     * Whether the spawner holds off once enough of its mob is already nearby.
     */
    @Volatile
    var checkMaxNearby = true
        private set

    /**
     * Whether the spawner only counts down while a player is close enough.
     */
    @Volatile
    var checkPlayerRange = true
        private set

    /**
     * Whether mobs that need darkness are held to it, so a torch disables a spawner as
     * it does in vanilla.
     */
    @Volatile
    var checkLightLevel = true
        private set

    /**
     * The most block light a darkness-spawning mob tolerates. Vanilla is 0.
     */
    @Volatile
    var maxLightLevel = 0
        private set

    /**
     * The most sky light a darkness-spawning mob tolerates. Vanilla rolls this against a
     * random threshold each attempt; a flat value is close enough and doesn't make
     * spawns flicker.
     */
    @Volatile
    var maxSkyLight = 7
        private set

    /**
     * The mobs that need light kept low rather than kept out. Vanilla stops a blaze or
     * silverfish spawner at light 12, not at light 1.
     */
    @Volatile
    var dimLightMobs: Set<EntityType> = setOf(EntityType.BLAZE, EntityType.SILVERFISH)
        private set

    /**
     * The most light, block and sky together, a [dimLightMobs] mob tolerates.
     */
    @Volatile
    var dimLightMax = 11
        private set

    /**
     * The dimensions darkness-spawning mobs are held to darkness in. Nether and end
     * monsters spawn in any light, so vanilla only applies it to the overworld.
     */
    @Volatile
    var lightEnvironments: Set<World.Environment> = setOf(World.Environment.NORMAL)
        private set

    /**
     * Mobs short enough to fit in a single block, so the block above them being solid
     * doesn't stop them. An approximation of vanilla's hitbox check, which is why the
     * cramped places these spawn in - mineshaft webs, stronghold crawlspaces - still work.
     */
    @Volatile
    var shortMobs: Set<EntityType> = emptySet()
        private set

    /**
     * How many places are tried for a single mob before it is given up on.
     */
    @Volatile
    var spawnAttempts = 10
        private set

    /**
     * How many blocks above and below the spawner a mob can be placed. Vanilla is 1.
     */
    @Volatile
    var verticalRange = 1
        private set

    /**
     * Shown on the spawner when a cycle puts mobs into the world.
     */
    @Volatile
    var spawnParticles = CycleParticles.NONE
        private set

    /**
     * Shown on the spawner when the spawn requirements stop a cycle: the nearby cap, the
     * chunk's limit, or nowhere with room or the right light.
     */
    @Volatile
    var blockedParticles = CycleParticles.NONE
        private set

    /**
     * Shown on the spawner when a cycle comes round while redstone has it switched off.
     */
    @Volatile
    var redstoneParticles = CycleParticles.NONE
        private set

    /**
     * Whether a spawner mob keeps the mount or rider vanilla's spawn randomisation can
     * give it: the chicken under a baby zombie, the skeleton on a spider.
     */
    @Volatile
    var allowJockeys = false
        private set

    /**
     * Whether a spawner mob can come out as a baby from vanilla's spawn randomisation,
     * as some zombies, piglins and the like do. With stacking on, one baby can carry a
     * whole cycle's worth of mobs, and the stack stays a baby until it is gone.
     */
    @Volatile
    var allowBabies = true
        private set

    /**
     * Whether mobs from placed spawners spawn with one heart (2 health).
     * Natural spawners keep their mobs' health until mined and placed again.
     */
    @Volatile
    var spawnOneHit = false
        private set

    /**
     * Whether a powered spawner stops spawning.
     */
    @Volatile
    var redstoneDeactivates = true
        private set

    /**
     * Whether a spawner with no EcoMobs data has its own settings written into it, so
     * that it can stack, hold a hologram and be picked up like any EcoMobs spawner.
     *
     * Ticking doesn't need this - the loop reads whichever settings a spawner has - so
     * turning it off leaves dungeon spawners exactly as the world generated them.
     */
    @Volatile
    var adoptVanillaSpawners = true
        private set

    /**
     * The most entities a chunk can hold before the spawners in it stop.
     *
     * This counts entities, not mobs. One stacked mob is one entity, however many mobs
     * it stands for: a stack of 60 counts as 1, the same as a single mob on its own. So
     * with mob stacking on, a limit of 50 can still mean thousands of mobs in a chunk.
     *
     * The point of the limit is the number of things the server has to tick, and a
     * stack is one thing to tick.
     *
     * 0 turns the limit off.
     */
    @Volatile
    var maxMobsPerChunk = 50
        private set

    fun reload(config: Config) {

        tickRate = config.getInt("spawners.tick-rate").coerceAtLeast(1).toLong()

        checkSpawnSpace = config.getBool("spawners.checks.spawn-space")
        requireSolidGround = config.getBool("spawners.checks.solid-ground")
        checkMaxNearby = config.getBool("spawners.checks.max-nearby")
        checkPlayerRange = config.getBool("spawners.checks.player-range")
        checkLightLevel = config.getBool("spawners.checks.light-level")
        maxLightLevel = config.getInt("spawners.checks.max-light-level").coerceAtLeast(0)
        maxSkyLight = config.getInt("spawners.checks.max-sky-light").coerceAtLeast(0)
        dimLightMobs = config.entityTypes("spawners.checks.dim-light-mobs")
        dimLightMax = config.getInt("spawners.checks.dim-light-max").coerceAtLeast(0)
        lightEnvironments = config.environments("spawners.checks.light-dimensions")
        shortMobs = config.entityTypes("spawners.checks.short-mobs")

        spawnAttempts = config.getInt("spawners.spawn-attempts").coerceAtLeast(1)
        verticalRange = config.getInt("spawners.vertical-range").coerceAtLeast(0)

        spawnParticles = config.cycleParticles("spawners.cycle-particles.spawn")
        blockedParticles = config.cycleParticles("spawners.cycle-particles.blocked")
        redstoneParticles = config.cycleParticles("spawners.cycle-particles.redstone")

        vanilla.reload(config)

        redstoneDeactivates = config.getBool("spawners.redstone-deactivates")
        allowJockeys = config.getBool("spawners.allow-jockeys")
        allowBabies = config.getBool("spawners.allow-babies")
        spawnOneHit = config.getBool("spawners.spawn-one-hit")
        maxMobsPerChunk = config.getInt("spawners.max-mobs-per-chunk").coerceAtLeast(0)
        adoptVanillaSpawners = config.getBool("spawners.adopt-vanilla-spawners")

        warnAboutLegacyKeys(config)
    }

    private fun Config.cycleParticles(path: String): CycleParticles {
        if (!getBool("$path.enabled")) {
            return CycleParticles.NONE
        }

        return CycleParticles(
            Particles.lookup(getString("$path.particle")),
            getInt("$path.amount").coerceAtLeast(1)
        )
    }

    private fun Config.entityTypes(path: String): Set<EntityType> =
        getStrings(path).mapNotNull { name ->
            entityTypeOrNull(name) ?: run {
                logger.warning("Unknown entity type '$name' in $path, skipping it.")
                null
            }
        }.toSet()

    private fun Config.environments(path: String): Set<World.Environment> =
        getStrings(path).mapNotNull { name ->
            World.Environment.entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: run {
                logger.warning("Unknown dimension '$name' in $path, skipping it.")
                null
            }
        }.toSet()

    private fun warnAboutLegacyKeys(config: Config) {

        if (!config.has("spawners.mode") && !config.has("spawners.all-spawners")) {
            return
        }

        logger.warning(
            "spawners.mode and spawners.all-spawners no longer do anything, and can be " +
                    "deleted from config.yml. EcoMobs now ticks every spawner, and the vanilla " +
                    "requirements it applies are the toggles under spawners.checks - all of " +
                    "which default to what vanilla does. If you were running mode: ecomobs, " +
                    "set spawners.checks.light-level and spawners.checks.spawn-space to false " +
                    "to get that behaviour back."
        )
    }
}
