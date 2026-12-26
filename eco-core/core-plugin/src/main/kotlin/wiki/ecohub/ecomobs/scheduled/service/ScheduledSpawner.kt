package wiki.ecohub.ecomobs.scheduled.service

import wiki.ecohub.ecomobs.api.event.EcoMobScheduledSpawnEvent
import wiki.ecohub.ecomobs.api.mob.SpawnReason
import wiki.ecohub.ecomobs.core.event.EventDispatcher
import wiki.ecohub.ecomobs.mobs.service.EcoMob
import wiki.ecohub.ecomobs.mobs.service.MobService
import java.util.UUID
import java.util.logging.Level
import org.bukkit.Bukkit
import org.bukkit.Chunk
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.entity.Mob
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.core.scheduler.EcoTask
import wiki.ecohub.game.entity.runOwned
import wiki.ecohub.game.world.isChunkReachable
import wiki.ecohub.game.world.isInLoadedChunk
import wiki.ecohub.game.world.runOwned
import wiki.ecohub.game.world.runOwnedAt
import wiki.ecohub.game.world.toDispatcher
import wiki.ecohub.rules.holder.EmptyProvidedHolder
import wiki.ecohub.ui.text.formatEco

private const val TICK_INTERVAL = 20L

private fun getEntityLoadedChunksAround(world: World, centreX: Int, centreZ: Int): List<Chunk>? {
    val chunks = mutableListOf<Chunk>()

    for (offsetX in -1..1) {
        for (offsetZ in -1..1) {
            val chunkX = centreX + offsetX
            val chunkZ = centreZ + offsetZ
            val isReachable = world.isChunkReachable(chunkX, chunkZ) && world.isChunkLoaded(chunkX, chunkZ)
            val chunk = if (isReachable) world.getBlockAt(chunkX shl 4, 0, chunkZ shl 4).chunk else null

            if (chunk == null || !chunk.isEntitiesLoaded) {
                return null
            }

            chunks += chunk
        }
    }

    return chunks
}

private fun isEntityTicking(location: Location): Boolean =
    location.isInLoadedChunk && location.chunk.loadLevel == Chunk.LoadLevel.ENTITY_TICKING

/**
 * Spawns every mob's scheduled points from one timer on the global thread.
 *
 * Nothing here loads a chunk: a point whose chunk is not loaded and entity-ticking waits.
 *
 * A failure on one point is logged and that point waits one interval, so it cannot stop the
 * other points or retry every second.
 */
class ScheduledSpawner(
    private val plugin: EcoPlugin,
    private val mobs: MobService,
    private val state: ScheduledSpawnState,
    private val events: EventDispatcher
) {
    private var task: EcoTask? = null

    fun start() {
        stop()

        task = plugin.scheduler.global().runTimer(TICK_INTERVAL, TICK_INTERVAL) {
            tick()
        }
    }

    fun stop() {
        task?.cancel()
        task = null
    }

    private fun tick() {
        for (mob in mobs.scheduled()) {
            val scheduledSpawn = mob.scheduledSpawn ?: continue

            for (point in scheduledSpawn.points) {
                guarded(scheduledSpawn, point) {
                    tickPoint(mob, scheduledSpawn, point)
                }
            }
        }
    }

    private inline fun guarded(scheduledSpawn: ScheduledSpawn, point: ScheduledPoint, block: () -> Unit) {
        runCatching(block).onFailure { exception ->
            plugin.logger.log(
                Level.SEVERE,
                "Scheduled spawn ${point.key} failed, retrying after one interval",
                exception
            )
            state.delay(point.key, scheduledSpawn.nextDue())
        }
    }

    private fun tickPoint(mob: EcoMob, scheduledSpawn: ScheduledSpawn, point: ScheduledPoint) {
        val pointState = state[point.key]

        for ((uuid, position) in pointState.mobs) {
            val living = mob.getLivingMob(uuid)

            if (living != null) {
                living.entity.runOwned(plugin) {
                    state.moved(point.key, uuid, living.entity.location.toMobPosition())
                }
            } else {
                checkLost(mob, scheduledSpawn, point, uuid, position)
            }
        }

        val location = if (pointState.canSpawn(point.maxAlive)) point.location else null

        if (location != null && location.isInLoadedChunk) {
            location.runOwned(plugin) {
                guarded(scheduledSpawn, point) {
                    trySpawn(mob, scheduledSpawn, point, location)
                }
            }
        }
    }

    private fun checkLost(
        mob: EcoMob,
        scheduledSpawn: ScheduledSpawn,
        point: ScheduledPoint,
        uuid: UUID,
        position: MobPosition
    ) {
        val world = Bukkit.getWorld(position.world) ?: return

        if (!world.isChunkLoaded(position.chunkX, position.chunkZ)) {
            return
        }

        world.runOwnedAt(chunkX = position.chunkX, chunkZ = position.chunkZ, plugin = plugin) {
            if (mob.getLivingMob(uuid) == null) {
                findOrFree(scheduledSpawn, point, uuid, world, position)
            }
        }
    }

    private fun findOrFree(
        scheduledSpawn: ScheduledSpawn,
        point: ScheduledPoint,
        uuid: UUID,
        world: World,
        position: MobPosition
    ) {
        val chunks = getEntityLoadedChunksAround(
            world = world,
            centreX = position.chunkX,
            centreZ = position.chunkZ
        ) ?: return

        val entity = chunks.firstNotNullOfOrNull { chunk ->
            chunk.entities.firstOrNull { it.uniqueId == uuid }
        } as? Mob

        if (entity != null && mobs.getLivingMob(entity) != null) {
            state.moved(point.key, uuid, entity.location.toMobPosition())
        } else {
            state.free(point.key, uuid, scheduledSpawn.nextDue())
        }
    }

    private fun canSpawnAt(scheduledSpawn: ScheduledSpawn, point: ScheduledPoint, location: Location): Boolean =
        isEntityTicking(location) &&
            state[point.key].canSpawn(point.maxAlive) &&
            scheduledSpawn.conditions.areMet(location.toDispatcher(), EmptyProvidedHolder)

    private fun trySpawn(mob: EcoMob, scheduledSpawn: ScheduledSpawn, point: ScheduledPoint, location: Location) {
        if (!canSpawnAt(scheduledSpawn, point, location)) {
            return
        }

        val living = mob.spawn(location, SpawnReason.SCHEDULED)

        if (living == null) {
            state.delay(point.key, scheduledSpawn.nextDue())
            return
        }

        living.entity.isPersistent = true
        living.entity.removeWhenFarAway = false
        living.entity.scheduledPoint = point.key

        val added = state.addIfRoom(
            point.key,
            living.entity.uniqueId,
            location.toMobPosition(),
            point.maxAlive,
            scheduledSpawn.nextDue()
        )

        if (added) {
            events.dispatch(EcoMobScheduledSpawnEvent(living, point.toApi()))
            sendBroadcast(scheduledSpawn, point, living.displayName, location)
        } else {
            living.discard()
        }
    }

    private fun sendBroadcast(
        scheduledSpawn: ScheduledSpawn,
        point: ScheduledPoint,
        name: String,
        location: Location
    ) {
        if (scheduledSpawn.broadcast.isEmpty()) {
            return
        }

        val lines = scheduledSpawn.broadcast.map { line ->
            line.replace(oldValue = "%mob%", newValue = name)
                .replace(oldValue = "%point%", newValue = point.id)
                .replace(oldValue = "%world%", newValue = point.worldName)
                .replace(oldValue = "%x%", newValue = location.blockX.toString())
                .replace(oldValue = "%y%", newValue = location.blockY.toString())
                .replace(oldValue = "%z%", newValue = location.blockZ.toString())
                .formatEco()
        }

        for (player in Bukkit.getOnlinePlayers()) {
            lines.forEach { player.sendMessage(it) }
        }
    }
}
