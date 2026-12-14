package com.willfp.ecomobs.spawners.integration

import com.willfp.ecomobs.core.event.EventDispatcher
import com.willfp.ecomobs.mobs.service.MobService
import com.willfp.ecomobs.spawners.service.PlacedSpawners
import com.willfp.ecomobs.spawners.service.SpawnerAnimations
import com.willfp.ecomobs.spawners.service.SpawnerAttributes
import com.willfp.ecomobs.spawners.service.SpawnerChecks
import com.willfp.ecomobs.spawners.service.SpawnerContext
import com.willfp.ecomobs.spawners.service.SpawnerCycle
import com.willfp.ecomobs.spawners.service.SpawnerService
import com.willfp.ecomobs.spawners.service.SpawnerSettings
import com.willfp.ecomobs.spawners.service.SpawnerSpawnLoop
import com.willfp.ecomobs.spawners.service.SpawnerSpawning
import com.willfp.ecomobs.spawners.service.SpawnerStackSettings
import com.willfp.ecomobs.spawners.service.SpawnerStacks
import com.willfp.ecomobs.spawners.service.VanillaSpawnerDefaults
import com.willfp.ecomobs.spawners.ui.SpawnerDisplay
import com.willfp.ecomobs.spawners.ui.SpawnerHolograms
import com.willfp.ecomobs.spawners.ui.SpawnerItemDisplay
import com.willfp.ecomobs.stacking.service.MobStacks
import org.bukkit.block.Block
import org.bukkit.event.Listener
import wiki.ecohub.config.Config
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.core.plugin.startup.Prerequisite

/** Wires the spawner slice, so the composition root only has to start and stop it. */
class SpawnerComponents(
    plugin: EcoPlugin,
    mobs: MobService,
    events: EventDispatcher,
    mobStacks: MobStacks
) {
    private val settings = SpawnerSettings(plugin.logger)
    private val stackSettings = SpawnerStackSettings()
    val animations = SpawnerAnimations { plugin.configYml }
    val context = SpawnerContext(plugin, mobs, events, settings, stackSettings, animations)
    val placed = PlacedSpawners()
    private val holograms = SpawnerHolograms(context, placed)
    val attributes = SpawnerAttributes(mobs, animations)
    val spawning = SpawnerSpawning(context)
    private val cycle = SpawnerCycle(context, SpawnerChecks(context), attributes, spawning, mobStacks)
    private val loop = SpawnerSpawnLoop(context, placed, cycle)
    private val display = SpawnerDisplay(context, placed, holograms, cycle)
    private val index = SpawnerIndexHandler(context, placed, holograms)
    val service = SpawnerService(settings.vanilla)
    val items = SpawnerItems(plugin, attributes, service)
    val itemDisplay = SpawnerItemDisplay(plugin, stackSettings, settings.vanilla)

    /** Whether mobs from placed spawners spawn with one heart. */
    val spawnOneHit: Boolean
        get() = settings.spawnOneHit

    /** The defaults vanilla spawners tick with. */
    val vanillaDefaults: VanillaSpawnerDefaults
        get() = settings.vanilla

    fun listeners(): List<Listener> = listOf(
        SpawnerHandler(context, placed, holograms, spawning),
        index,
        SpawnerStackHandler(context, SpawnerStacks(context, placed, holograms)),
        if (Prerequisite.HAS_PAPER.isMet) {
            PaperSpawnerPickBlockHandler(context)
        } else {
            SpigotSpawnerPickBlockHandler(context)
        }
    )

    fun survivesExplosion(block: Block): Boolean = index.survivesExplosion(block)

    /**
     * Chunks loaded before the plugin enabled never fire a ChunkLoadEvent, and a
     * config change can flip which spawners are tracked, so the index is rebuilt here.
     */
    fun reload(config: Config) {
        animations.reload(config)
        stackSettings.reload(config)
        settings.reload(config)
        context.hitboxes.clear()
        index.indexLoadedChunks()
        display.start()
        loop.start()
    }

    fun refreshHolograms() {
        holograms.reloadAll()
    }

    fun stop() {
        display.stop()
        loop.stop()
        holograms.clear()
        placed.clear()
    }
}
