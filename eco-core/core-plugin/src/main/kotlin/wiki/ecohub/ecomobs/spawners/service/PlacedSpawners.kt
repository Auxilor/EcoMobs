package wiki.ecohub.ecomobs.spawners.service

import java.util.Collections
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import org.bukkit.Bukkit
import org.bukkit.Chunk
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.block.CreatureSpawner

/**
 * Every spawner EcoMobs tracks, whether or not its chunk is loaded right now.
 *
 * The index outlives chunk unloads on purpose: it is rebuilt a chunk at a time whenever
 * one loads, and every consumer skips spawners in unloaded chunks, so a chunk going away
 * and coming back can't lose a spawner. Dropping entries on unload instead would leave
 * every spawner in a chunk that was already loaded when the plugin enabled untracked,
 * as no [org.bukkit.event.world.ChunkLoadEvent] is ever fired for those.
 *
 * `byChunk`: The tracked locations in each chunk, so a chunk can be rebuilt without walking
 * every spawner on the server, and so the tick loops can dispatch one task per
 * occupied chunk instead of one per spawner.
 */
class PlacedSpawners {
    private val loaded = ConcurrentHashMap<Location, PlacedSpawner>()

    private val byChunk = ConcurrentHashMap<ChunkPos, MutableSet<Location>>()

    fun set(location: Location, spawner: PlacedSpawner) {
        loaded[location] = spawner
        index(location)
    }

    /**
     * Tracks a spawner unless one is already tracked there, returning whether it was added.
     */
    fun setIfAbsent(location: Location, spawner: PlacedSpawner): Boolean {
        if (loaded.putIfAbsent(location, spawner) != null) {
            return false
        }

        index(location)
        return true
    }

    /**
     * The spawner tracked at [location], or null if there isn't one.
     *
     * The spawner is returned whether or not its chunk is loaded, so callers that touch
     * the world still need to check that themselves.
     */
    operator fun get(location: Location): PlacedSpawner? = loaded[location]

    /**
     * Every spawner tracked in the chunk at [chunkX], [chunkZ] in [world], without
     * needing the chunk itself, and so without loading it.
     *
     * The returned collection is an unmodifiable snapshot: tracking a spawner is done
     * through [set] and [remove], never by writing to this.
     */
    fun inChunk(world: World, chunkX: Int, chunkZ: Int): Collection<PlacedSpawner> {
        val locations = byChunk[ChunkPos(world = world.uid, x = chunkX, z = chunkZ)] ?: return emptyList()

        return Collections.unmodifiableList(locations.mapNotNull { loaded[it] })
    }

    /**
     * Re-reads [state] into the index, for after its data has been written.
     */
    fun sync(state: CreatureSpawner) {
        set(state.location, state.toPlacedSpawner())
    }

    /**
     * Dropped wholesale once empty, so the index doesn't grow a key per chunk
     * that ever held a spawner.
     */
    fun remove(location: Location) {
        if (loaded.remove(location) == null) {
            return
        }

        val pos = chunkPosOf(location) ?: return

        byChunk.computeIfPresent(pos) { _, locations ->
            locations.remove(location)

            locations.ifEmpty { null }
        }
    }

    /**
     * Drops everything tracked in [chunk], for rebuilding it from the chunk's own
     * block entities.
     */
    fun removeChunk(chunk: Chunk) {
        val locations = byChunk.remove(ChunkPos(world = chunk.world.uid, x = chunk.x, z = chunk.z)) ?: return

        for (location in locations) {
            loaded.remove(location)
        }
    }

    /**
     * Removed from the index first, so the locations are still reachable even
     * once the world reference behind them has gone.
     */
    fun removeWorld(world: World) {
        val uid = world.uid

        for (pos in byChunk.keys) {
            if (pos.world == uid) {
                byChunk.remove(pos)?.forEach { loaded.remove(it) }
            }
        }
    }

    fun clear() {
        loaded.clear()
        byChunk.clear()
    }

    val values: Collection<PlacedSpawner>
        get() = loaded.values

    /**
     * Runs [action] once per chunk holding tracked spawners, with the spawners in it.
     *
     * Chunks in worlds that have since unloaded are skipped. The collection passed in is
     * a snapshot, so it must only be read.
     */
    fun forEachChunk(action: (World, Int, Int, Collection<PlacedSpawner>) -> Unit) {
        for ((pos, locations) in byChunk) {
            val world = if (locations.isEmpty()) null else Bukkit.getWorld(pos.world)

            if (world != null) {
                action(world, pos.x, pos.z, inChunk(world = world, chunkX = pos.x, chunkZ = pos.z))
            }
        }
    }

    private fun index(location: Location) {
        val pos = chunkPosOf(location) ?: return

        byChunk.computeIfAbsent(pos) { ConcurrentHashMap.newKeySet() }
            .add(location)
    }
}

private fun chunkPosOf(location: Location): ChunkPos? {
    val world = if (location.isWorldLoaded) location.world else null

    return world?.let { ChunkPos(world = it.uid, x = location.blockX shr 4, z = location.blockZ shr 4) }
}

private data class ChunkPos(val world: UUID, val x: Int, val z: Int)
