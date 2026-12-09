package com.willfp.ecomobs.spawners.service

import com.willfp.ecomobs.api.event.EcoMobSpawnerTickEvent
import com.willfp.ecomobs.stacking.service.MobStacks
import kotlin.random.Random
import org.bukkit.Location
import org.bukkit.block.CreatureSpawner
import org.bukkit.entity.EntityType
import org.bukkit.entity.Player

private const val BLOCK_CENTRE = 0.5
private const val CHUNK_SHIFT = 4

/**
 * Runs the spawn cycles and particle animations of placed spawners.
 *
 * In `isPlayerInRange`: Only the players near the spawner, whose region this tick already owns.
 * world.players would reach players being ticked on other regions.
 *
 * In `spawnCycle`: A stack of spawners spawns as many mobs as it holds, on the one cycle.
 *
 * In `spawnCycle`: How much room the chunk has left for this spawner's mob. Only mobs of the same
 * kind count, and it counts entities, not mobs, so a stack of sixty is one.
 *
 * In `spawnCycle`: With mob stacking on, the cycle goes in as stack size rather than as an entity
 * per mob, which is what keeps a wall of spawners from filling the world.
 *
 * In `spawnCycle`: A mob with nowhere to go is lost rather than retried elsewhere, which is
 * what vanilla does with a failed attempt.
 *
 * In `findSpawnLocation`: A spawner on a chunk border can pick a spot in the unloaded chunk next
 * door, and reading its block would load it on the spot.
 *
 * `spawnCycle`: Runs one spawn cycle. BLOCKED is a cycle the spawn requirements stopped - the
 * nearby cap, the chunk's budget, nowhere to stand - and SKIPPED one that had
 * nothing to spawn or was cancelled by another plugin, which isn't a failure.
 *
 * `showParticles`: A puff of [particles] around the spawner, so a player can see what the cycle did
 * rather than wondering whether the spawner is ticking at all.
 *
 * Each particle goes at its own random point in the block, as eco's particles spawn
 * with no spread of their own and would otherwise all land on the one spot.
 *
 * `spawnStacked`: Puts the cycle into the nearest stack, or into one new stacked mob when there is
 * no stack nearby to join.
 *
 * Whatever doesn't fit is dropped: a full stack next to the spawner holds it up the
 * same way the nearby cap does, rather than the spawner working around it with more
 * entities.
 *
 * `findSpawnLocation`: Somewhere within [spawnRange] that [type] can spawn, or null if nothing tried works.
 *
 * `randomSpawnLocation`: Vanilla's spawn offset: anywhere in the spawn range horizontally, and up to
 * [SpawnerSettings.verticalRange] blocks either side of the spawner vertically.
 */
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
            location.clone().add(BLOCK_CENTRE, BLOCK_CENTRE, BLOCK_CENTRE),
            tick,
            data.particle
        )
    }

    /**
     * Runs the spawner loop, [elapsed] ticks on from the last run.
     *
     * Like vanilla, a spawner only counts down while a player is close enough.
     *
     * The cycle still runs down while the spawner is switched off, so cutting the
     * power doesn't hand back a spawn that was held.
     */
    fun tickSpawning(spawner: PlacedSpawner, elapsed: Int) {
        val location = spawner.location
        val vanilla = context.settings.vanilla

        if (context.settings.checkPlayerRange &&
            !isPlayerInRange(location, spawner.playerRange ?: vanilla.playerRange)
        ) {
            return
        }

        val cooldown = (spawner.spawnCooldown ?: Random.nextInt(
            from = vanilla.delayMin,
            until = vanilla.delayMax + 1
        )) - elapsed
        spawner.spawnCooldown = cooldown

        val state = if (cooldown <= 0) location.block.state as? CreatureSpawner else null

        if (state != null) {
            spawner.playerRange = state.effectivePlayerRange(vanilla)
            spawner.spawnCooldown = randomDelay(state)

            if (checks.isDeactivatedByRedstone(location.block)) {
                showParticles(location, context.settings.redstoneParticles)
            } else {
                attemptSpawns(location, state)
            }
        }
    }

    private fun isPlayerInRange(location: Location, playerRange: Int): Boolean {
        val world = location.world ?: return false
        val range = playerRange.toDouble()
        val rangeSquared = range * range

        return world.getNearbyEntities(location, range, range, range) { it is Player }
            .any { it.location.distanceSquared(location) <= rangeSquared }
    }

    private fun randomDelay(state: CreatureSpawner): Int {
        val min = state.effectiveDelayMin(context.settings.vanilla).coerceAtLeast(1)
        val max = state.effectiveDelayMax(context.settings.vanilla)

        return if (max <= min) min else Random.nextInt(from = min, until = max + 1)
    }

    private fun attemptSpawns(location: Location, state: CreatureSpawner) {
        when (spawnCycle(location, state)) {
            CycleResult.SPAWNED -> showParticles(location, context.settings.spawnParticles)
            CycleResult.BLOCKED -> showParticles(location, context.settings.blockedParticles)
            CycleResult.SKIPPED -> Unit
        }
    }

    private fun spawnCycle(location: Location, state: CreatureSpawner): CycleResult {
        val mobId = state.effectiveMob ?: return CycleResult.SKIPPED
        val spawnRange = state.effectiveSpawnRange(context.settings.vanilla)
        val isValid = attributes.isValidMob(mobId)

        if (!isValid) {
            spawning.warnUnknownMob(location, mobId)
        }

        val isCrowded = isValid && context.settings.checkMaxNearby &&
            checks.countNearby(location, spawnRange, mobId) >= state.effectiveMaxNearby(context.settings.vanilla)

        return if (!isValid || isCrowded) CycleResult.BLOCKED else fireTick(location, state, mobId, spawnRange)
    }

    private fun fireTick(location: Location, state: CreatureSpawner, mobId: String, spawnRange: Int): CycleResult {
        val stackSize = if (context.stackSettings.enabled) state.spawner.stackSize else 1
        val noAI = state.spawner.noAI

        val tickEvent = EcoMobSpawnerTickEvent(
            location,
            mobId,
            state.effectiveSpawnCount(context.settings.vanilla),
            stackSize
        )

        val toSpawn = if (context.events.dispatch(tickEvent)) {
            tickEvent.spawnCount.coerceAtLeast(0) * tickEvent.stackSize.coerceAtLeast(0)
        } else {
            0
        }
        val budget = if (toSpawn > 0) checks.entityBudget(location, mobId) else 0

        return when {
            toSpawn <= 0 -> {
                CycleResult.SKIPPED
            }

            budget <= 0 -> {
                CycleResult.BLOCKED
            }

            mobStacks.settings.enabled -> {
                spawnStacked(location, mobId, toSpawn, noAI, spawnRange)
            }

            else -> {
                val type = spawning.resolveEntityType(mobId)
                var spawnedAny = false

                repeat(minOf(a = toSpawn, b = budget)) {
                    val spawnLocation = findSpawnLocation(location, spawnRange, type)

                    if (spawnLocation != null) {
                        spawning.spawnFromSpawner(
                            spawnerLocation = location,
                            location = spawnLocation,
                            mobId = mobId,
                            noAI = noAI
                        )
                        spawnedAny = true
                    }
                }

                if (spawnedAny) CycleResult.SPAWNED else CycleResult.BLOCKED
            }
        }
    }

    private fun showParticles(location: Location, particles: CycleParticles) {
        val particle = particles.particle

        repeat(particles.amount) {
            particle.spawn(
                location.clone().add(Random.nextDouble(), Random.nextDouble(), Random.nextDouble())
            )
        }
    }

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

        if (spawnLocation != null) {
            spawning.spawnFromSpawner(
                spawnerLocation = location,
                location = spawnLocation,
                mobId = mobId,
                noAI = noAI,
                stackSize = toSpawn.coerceAtMost(mobStacks.settings.maxSize)
            )
        }

        return if (spawnLocation != null) CycleResult.SPAWNED else CycleResult.BLOCKED
    }

    private fun findSpawnLocation(location: Location, spawnRange: Int, type: EntityType?): Location? {
        val world = location.world ?: return null
        var found: Location? = null
        var attempts = 0

        while (found == null && attempts < context.settings.spawnAttempts) {
            attempts++
            val candidate = randomSpawnLocation(location, spawnRange)
            val isLoaded = world.isChunkLoaded(candidate.blockX shr CHUNK_SHIFT, candidate.blockZ shr CHUNK_SHIFT)

            if (isLoaded && checks.canSpawnAt(candidate, type)) {
                found = candidate
            }
        }

        return found
    }

    private fun randomSpawnLocation(location: Location, spawnRange: Int): Location {
        val vertical = context.settings.verticalRange

        val x = location.x + 0.5 + (Random.nextDouble() - Random.nextDouble()) * spawnRange
        val y = location.y + Random.nextInt(from = -vertical, until = vertical + 1)
        val z = location.z + 0.5 + (Random.nextDouble() - Random.nextDouble()) * spawnRange

        return Location(location.world, x, y, z)
    }
}

private enum class CycleResult {
    SPAWNED,
    BLOCKED,
    SKIPPED
}
