package com.willfp.ecomobs.spawners.service

import com.willfp.ecomobs.api.event.EcoMobSpawnerTickEvent
import com.willfp.ecomobs.stacking.service.MobStacks
import kotlin.random.Random
import org.bukkit.Location
import org.bukkit.block.CreatureSpawner
import org.bukkit.entity.EntityType
import org.bukkit.entity.Player

/** Runs the spawn cycles and particle animations of placed spawners. */
class SpawnerCycle(
    private val context: SpawnerContext,
    private val checks: SpawnerChecks,
    private val attributes: SpawnerAttributes,
    private val spawning: SpawnerSpawning,
    private val mobStacks: MobStacks
) {
    /** Plays the spawner's particle animation. */
    fun tickAnimation(spawner: PlacedSpawner, tick: Int) {
        val location = spawner.location
        val id = spawner.animationId?.takeIf { it != "none" } ?: return
        val data = context.animations[id] ?: return
        data.animation.spawnParticle(
            location.clone().add(0.5, 0.5, 0.5),
            tick,
            data.particle
        )
    }

    /**
     * Runs the spawner loop, [elapsed] ticks on from the last run.
     */
    fun tickSpawning(spawner: PlacedSpawner, elapsed: Int) {
        val location = spawner.location
        val vanilla = context.settings.vanilla

        // Like vanilla, a spawner only counts down while a player is close enough.
        if (context.settings.checkPlayerRange &&
            !isPlayerInRange(location, spawner.playerRange ?: vanilla.playerRange)
        ) {
            return
        }

        val cooldown = (spawner.spawnCooldown ?: Random.nextInt(vanilla.delayMin, vanilla.delayMax + 1)) - elapsed
        spawner.spawnCooldown = cooldown

        if (cooldown > 0) {
            return
        }

        val state = location.block.state as? CreatureSpawner ?: return

        spawner.playerRange = state.effectivePlayerRange(vanilla)
        spawner.spawnCooldown = randomDelay(state)

        // The cycle still runs down while the spawner is switched off, so cutting the
        // power doesn't hand back a spawn that was held.
        if (checks.isDeactivatedByRedstone(location.block)) {
            showParticles(location, context.settings.redstoneParticles)
            return
        }

        attemptSpawns(location, state)
    }

    private fun isPlayerInRange(location: Location, playerRange: Int): Boolean {
        val world = location.world ?: return false
        val range = playerRange.toDouble()
        val rangeSquared = range * range

        // Only the players near the spawner, whose region this tick already owns.
        // world.players would reach players being ticked on other regions.
        return world.getNearbyEntities(location, range, range, range) { it is Player }
            .any { it.location.distanceSquared(location) <= rangeSquared }
    }

    private fun randomDelay(state: CreatureSpawner): Int {
        val min = state.effectiveDelayMin(context.settings.vanilla).coerceAtLeast(1)
        val max = state.effectiveDelayMax(context.settings.vanilla)

        return if (max <= min) min else Random.nextInt(min, max + 1)
    }

    private fun attemptSpawns(location: Location, state: CreatureSpawner) {
        when (spawnCycle(location, state)) {
            CycleResult.SPAWNED -> showParticles(location, context.settings.spawnParticles)
            CycleResult.BLOCKED -> showParticles(location, context.settings.blockedParticles)
            CycleResult.SKIPPED -> Unit
        }
    }

    /**
     * Runs one spawn cycle. BLOCKED is a cycle the spawn requirements stopped - the
     * nearby cap, the chunk's budget, nowhere to stand - and SKIPPED one that had
     * nothing to spawn or was cancelled by another plugin, which isn't a failure.
     */
    private fun spawnCycle(location: Location, state: CreatureSpawner): CycleResult {
        val mobId = state.effectiveMob ?: return CycleResult.SKIPPED

        if (!attributes.isValidMob(mobId)) {
            spawning.warnUnknownMob(location, mobId)
            return CycleResult.BLOCKED
        }
        val spawnRange = state.effectiveSpawnRange(context.settings.vanilla)

        if (context.settings.checkMaxNearby &&
            checks.countNearby(location, spawnRange, mobId) >= state.effectiveMaxNearby(context.settings.vanilla)
        ) {
            return CycleResult.BLOCKED
        }

        // A stack of spawners spawns as many mobs as it holds, on the one cycle.
        val stackSize = if (context.stackSettings.enabled) state.spawner.stackSize else 1
        val noAI = state.spawner.noAI

        val tickEvent = EcoMobSpawnerTickEvent(
            location,
            mobId,
            state.effectiveSpawnCount(context.settings.vanilla),
            stackSize
        )

        if (!context.events.dispatch(tickEvent)) {
            return CycleResult.SKIPPED
        }

        val toSpawn = tickEvent.spawnCount.coerceAtLeast(0) * tickEvent.stackSize.coerceAtLeast(0)

        if (toSpawn <= 0) {
            return CycleResult.SKIPPED
        }

        // How much room the chunk has left for this spawner's mob. Only mobs of the same
        // kind count, and it counts entities, not mobs, so a stack of sixty is one.
        val budget = checks.entityBudget(location, mobId)

        if (budget <= 0) {
            return CycleResult.BLOCKED
        }

        // With mob stacking on, the cycle goes in as stack size rather than as an entity
        // per mob, which is what keeps a wall of spawners from filling the world.
        if (mobStacks.settings.enabled) {
            return spawnStacked(location, mobId, toSpawn, noAI, spawnRange)
        }

        val type = spawning.resolveEntityType(mobId)

        var spawnedAny = false

        repeat(minOf(toSpawn, budget)) {
            // A mob with nowhere to go is lost rather than retried elsewhere, which is
            // what vanilla does with a failed attempt.
            val spawnLocation = findSpawnLocation(location, spawnRange, type) ?: return@repeat

            spawning.spawnFromSpawner(location, spawnLocation, mobId, noAI)
            spawnedAny = true
        }

        return if (spawnedAny) CycleResult.SPAWNED else CycleResult.BLOCKED
    }

    /**
     * A puff of [particles] around the spawner, so a player can see what the cycle did
     * rather than wondering whether the spawner is ticking at all.
     *
     * Each particle goes at its own random point in the block, as eco's particles spawn
     * with no spread of their own and would otherwise all land on the one spot.
     */
    private fun showParticles(location: Location, particles: CycleParticles) {
        val particle = particles.particle

        repeat(particles.amount) {
            particle.spawn(
                location.clone().add(Random.nextDouble(), Random.nextDouble(), Random.nextDouble())
            )
        }
    }

    /**
     * Puts the cycle into the nearest stack, or into one new stacked mob when there is
     * no stack nearby to join.
     *
     * Whatever doesn't fit is dropped: a full stack next to the spawner holds it up the
     * same way the nearby cap does, rather than the spawner working around it with more
     * entities.
     */
    private fun spawnStacked(
        location: Location,
        mobId: String,
        toSpawn: Int,
        noAI: Boolean,
        spawnRange: Int
    ): CycleResult {
        if (mobStacks.addToNearbyStack(location, mobId, toSpawn) > 0) {
            return CycleResult.SPAWNED
        }

        val spawnLocation = findSpawnLocation(location, spawnRange, spawning.resolveEntityType(mobId))
            ?: return CycleResult.BLOCKED

        spawning.spawnFromSpawner(
            location,
            spawnLocation,
            mobId,
            noAI,
            toSpawn.coerceAtMost(mobStacks.settings.maxSize)
        )

        return CycleResult.SPAWNED
    }

    /**
     * Somewhere within [spawnRange] that [type] can spawn, or null if nothing tried works.
     */
    private fun findSpawnLocation(location: Location, spawnRange: Int, type: EntityType?): Location? {
        val world = location.world ?: return null

        repeat(context.settings.spawnAttempts) {
            val candidate = randomSpawnLocation(location, spawnRange)

            // A spawner on a chunk border can pick a spot in the unloaded chunk next
            // door, and reading its block would load it on the spot.
            if (!world.isChunkLoaded(candidate.blockX shr 4, candidate.blockZ shr 4)) {
                return@repeat
            }

            if (checks.canSpawnAt(candidate, type)) {
                return candidate
            }
        }

        return null
    }

    /**
     * Vanilla's spawn offset: anywhere in the spawn range horizontally, and up to
     * [SpawnerSettings.verticalRange] blocks either side of the spawner vertically.
     */
    private fun randomSpawnLocation(location: Location, spawnRange: Int): Location {
        val vertical = context.settings.verticalRange

        val x = location.x + 0.5 + (Random.nextDouble() - Random.nextDouble()) * spawnRange
        val y = location.y + Random.nextInt(-vertical, vertical + 1)
        val z = location.z + 0.5 + (Random.nextDouble() - Random.nextDouble()) * spawnRange

        return Location(location.world, x, y, z)
    }
}

private enum class CycleResult {
    SPAWNED,
    BLOCKED,
    SKIPPED
}
