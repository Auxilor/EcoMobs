package wiki.ecohub.ecomobs.spawners.integration

import wiki.ecohub.ecomobs.api.event.EcoMobSpawnerExplodeEvent
import wiki.ecohub.ecomobs.spawners.service.PlacedSpawners
import wiki.ecohub.ecomobs.spawners.service.SpawnerContext
import wiki.ecohub.ecomobs.spawners.service.adoptVanillaSettings
import wiki.ecohub.ecomobs.spawners.service.spawner
import wiki.ecohub.ecomobs.spawners.service.toPlacedSpawner
import wiki.ecohub.ecomobs.spawners.ui.SpawnerHolograms
import org.bukkit.Chunk
import org.bukkit.Location
import org.bukkit.block.Block
import org.bukkit.block.CreatureSpawner
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.world.ChunkLoadEvent
import org.bukkit.event.world.ChunkUnloadEvent
import org.bukkit.event.world.WorldUnloadEvent
import wiki.ecohub.game.world.forEachLoadedChunk

/** Keeps the spawner index in step with the chunks and worlds that load, and the blocks that explode. */
class SpawnerIndexHandler(
    private val context: SpawnerContext,
    private val placed: PlacedSpawners,
    private val holograms: SpawnerHolograms
) : Listener {
    /**
     * Indexes the chunk a tick later: on Spigot, reading its block entities during the event
     * updates the chunk tickets while the server is already updating them, which crashes it.
     */
    @EventHandler
    fun handleChunkLoad(event: ChunkLoadEvent) {
        val chunk = event.chunk

        context.plugin.scheduler.atChunk(chunk.world, chunkX = chunk.x, chunkZ = chunk.z).run {
            if (chunk.isLoaded) {
                indexChunk(chunk)
            }
        }
    }

    /**
     * Rebuilds the tracked spawners in [chunk] from the chunk's own block entities.
     *
     * Everything previously tracked there is dropped first, so a spawner broken while the
     * chunk was unloaded, or a mid-session config change, can't leave a stale entry behind.
     *
     * Every spawner is tracked, not only EcoMobs' own, as the loop ticks them all.
     *
     * Spawners the world generated carry no EcoMobs data, so they are given
     * their own settings as they come into reach. Written once - a spawner that
     * has been adopted is left alone on every later chunk load.
     *
     * Held until the whole chunk is tracked, so columns are seen as complete.
     */
    fun indexChunk(chunk: Chunk) {
        placed.removeChunk(chunk)

        val loaded = mutableListOf<Location>()

        for (blockState in chunk.tileEntities) {
            if (blockState !is CreatureSpawner) continue

            if (context.settings.adoptVanillaSpawners && blockState.adoptVanillaSettings()) {
                blockState.update(true, false)
            }

            placed.set(
                blockState.location,
                blockState.toPlacedSpawner()
            )

            loaded += blockState.location
        }

        for (location in loaded) {
            holograms.refresh(location)
        }
    }

    /**
     * Indexes every chunk that is already loaded, for the chunks that were loaded before
     * the plugin enabled and so will never fire a [ChunkLoadEvent].
     */
    fun indexLoadedChunks() {
        forEachLoadedChunk(context.plugin, ::indexChunk)
    }

    /**
     * The index deliberately survives the unload; only the holograms, which are real
     * entities in the chunk, go away with it.
     */
    @EventHandler
    fun handleChunkUnload(event: ChunkUnloadEvent) {
        holograms.removeChunk(event.chunk)
    }

    @EventHandler
    fun handleWorldUnload(event: WorldUnloadEvent) {
        placed.removeWorld(event.world)
        holograms.removeWorld(event.world)
    }

    /**
     * Whether the spawner [block] is taken out of the explosion's block list, which is how a spawner
     * is left standing. Anything that does go up stops being tracked here.
     */
    fun survivesExplosion(block: Block): Boolean {
        val state = block.state as? CreatureSpawner ?: return false

        val isProtected = if (state.spawner.isCustomSpawner) {
            val explodeEvent = EcoMobSpawnerExplodeEvent(
                block.location,
                state.spawner.mob,
                state.spawner.stackSize,
                state.spawner.explosionProof
            )

            context.events.dispatch(explodeEvent)
            explodeEvent.isProtected
        } else {
            false
        }

        if (!isProtected) {
            placed.remove(block.location)
            holograms.refresh(block.location)
        }

        return isProtected
    }
}
