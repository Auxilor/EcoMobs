package com.willfp.ecomobs.stacking

import com.willfp.ecomobs.plugin
import org.bukkit.entity.EntityType

/**
 * The stacking settings, cached so the hot loop doesn't re-read the config every tick.
 */
object StackSettings {
    var enabled = false
        private set

    var radius = 8.0
        private set

    var maxSize = 64
        private set

    private var overrides = emptyMap<String, StackOverride>()

    var sweepRate = 100
        private set

    var killWholeStack = false
        private set

    var hideDeathAnimation = false
        private set

    var matchAge = true
        private set

    var nameplate = ""
        private set

    /**
     * Whether only mobs from spawners stack, leaving natural spawns, spawn eggs and
     * every other source alone.
     */
    @Volatile
    var spawnerMobsOnly = false
        private set

    /**
     * Whether mobs from a spawner the world generated, that no player has placed, stack.
     */
    @Volatile
    var naturalSpawnerMobs = true
        private set

    var blacklist = emptySet<String>()
        private set

    /**
     * The blacklist's vanilla entity types, resolved once here so the merge loop doesn't
     * lowercase a type name per mob it looks at.
     */
    var blacklistTypes = emptySet<EntityType>()
        private set

    /**
     * The most merges done in a single tick. 0 is no limit.
     */
    var maxMergesPerTick = 20
        private set

    var excludeTamed = true
        private set

    var excludeLeashed = true
        private set

    var excludeMounted = true
        private set

    var excludeRidden = true
        private set

    var excludeNamed = true
        private set

    /**
     * The most mobs a stack of [mobId] can hold: its own limit, or the global one.
     */
    fun maxSizeFor(mobId: String): Int =
        overrides[mobId.lowercase()]?.maxSize ?: maxSize

    fun reload() {
        val config = plugin.configYml

        enabled = config.getBool("stacking.enabled")
        radius = config.getDouble("stacking.radius")
        maxSize = config.getInt("stacking.max-size").coerceAtLeast(2)
        overrides = config.stackOverrides("stacking.mob-overrides")
        sweepRate = config.getInt("stacking.sweep-rate").coerceAtLeast(1)
        killWholeStack = config.getBool("stacking.kill-whole-stack")
        hideDeathAnimation = config.getBool("stacking.hide-death-animation")
        matchAge = config.getBool("stacking.match-age")
        nameplate = config.getString("stacking.nameplate")
        spawnerMobsOnly = config.getBool("stacking.spawner-mobs-only")
        naturalSpawnerMobs = config.getBool("stacking.natural-spawner-mobs")
        blacklist = config.getStrings("stacking.blacklist").map { it.lowercase() }.toSet()
        blacklistTypes = EntityType.entries.filter { it.name.lowercase() in blacklist }.toSet()
        maxMergesPerTick = config.getInt("stacking.max-merges-per-tick").coerceAtLeast(0)

        excludeTamed = config.getBool("stacking.exclude.tamed")
        excludeLeashed = config.getBool("stacking.exclude.leashed")
        excludeMounted = config.getBool("stacking.exclude.mounted")
        excludeRidden = config.getBool("stacking.exclude.ridden")
        excludeNamed = config.getBool("stacking.exclude.named")
    }
}
