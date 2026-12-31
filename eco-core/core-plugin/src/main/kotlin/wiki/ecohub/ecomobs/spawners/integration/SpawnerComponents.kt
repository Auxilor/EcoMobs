package wiki.ecohub.ecomobs.spawners.integration

import wiki.ecohub.ecomobs.core.event.EventDispatcher
import wiki.ecohub.ecomobs.mobs.service.MobService
import wiki.ecohub.ecomobs.spawners.service.PlacedSpawners
import wiki.ecohub.ecomobs.spawners.service.SpawnerAnimations
import wiki.ecohub.ecomobs.spawners.service.SpawnerAttributes
import wiki.ecohub.ecomobs.spawners.service.SpawnerChecks
import wiki.ecohub.ecomobs.spawners.service.SpawnerContext
import wiki.ecohub.ecomobs.spawners.service.SpawnerCycle
import wiki.ecohub.ecomobs.spawners.service.SpawnerLookupArguments
import wiki.ecohub.ecomobs.spawners.service.SpawnerService
import wiki.ecohub.ecomobs.spawners.service.SpawnerSettings
import wiki.ecohub.ecomobs.spawners.service.SpawnerSpawnLoop
import wiki.ecohub.ecomobs.spawners.service.SpawnerSpawning
import wiki.ecohub.ecomobs.spawners.service.SpawnerStackSettings
import wiki.ecohub.ecomobs.spawners.service.SpawnerStacks
import wiki.ecohub.ecomobs.spawners.service.VanillaSpawnerDefaults
import wiki.ecohub.ecomobs.spawners.ui.SpawnerDisplay
import wiki.ecohub.ecomobs.spawners.ui.SpawnerHolograms
import wiki.ecohub.ecomobs.spawners.ui.SpawnerItemDisplay
import wiki.ecohub.ecomobs.stacking.service.MobStacks
import org.bukkit.block.Block
import org.bukkit.event.Listener
import wiki.ecohub.config.Config
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.core.plugin.startup.Prerequisite

/** Wires the spawner slice, so the composition root only has to start and stop it. */
class SpawnerComponents(
    plugin: EcoPlugin,
    private val settings: SpawnerSettings,
    mobs: MobService,
    events: EventDispatcher,
    mobStacks: MobStacks
) {
    val animations = SpawnerAnimations { plugin.configYml }
    val attributes = SpawnerAttributes(mobs, animations)
    private val stackSettings = SpawnerStackSettings(plugin.logger) { attributes.isValidMob(it) }
    val context = SpawnerContext(plugin, mobs, events, settings, stackSettings, animations)
    val placed = PlacedSpawners()
    private val holograms = SpawnerHolograms(context, placed)
    val spawning = SpawnerSpawning(context)
    private val cycle = SpawnerCycle(context, SpawnerChecks(context), attributes, spawning, mobStacks)
    private val loop = SpawnerSpawnLoop(context, placed, holograms, cycle)
    private val display = SpawnerDisplay(context, placed, holograms, cycle)
    private val index = SpawnerIndexHandler(context, placed, holograms)
    val service = SpawnerService(settings.vanilla)
    val items = SpawnerItems(plugin, attributes, service)
    private val lookupArguments = SpawnerLookupArguments(attributes, settings.vanilla)
    val argParser = SpawnerArgParser(lookupArguments)
    private val writer = SpawnerBlockWriter(context, placed, holograms, spawning)
    val blocks = SpawnerBlocks(plugin, attributes, writer)
    val blockArgParser = SpawnerBlockArgParser(lookupArguments, service, writer)
    val itemDisplay = SpawnerItemDisplay(plugin, stackSettings, settings.vanilla)

    /** The defaults vanilla spawners tick with. */
    val vanillaDefaults: VanillaSpawnerDefaults
        get() = settings.vanilla

    /**
     * The spawner listeners.
     *
     * Before 1.21.4 a creative client picks blocks itself, so Paper's pick block event isn't
     * called for it.
     */
    fun listeners(): List<Listener> = listOf(
        SpawnerHandler(context, placed, holograms, writer),
        index,
        SpawnerStackHandler(context, SpawnerStacks(context, placed, holograms)),
        if (Prerequisite.HAS_PAPER.isMet && Prerequisite.hasVersion(major = 1, minor = 21, patch = 4).isMet) {
            PaperSpawnerPickBlockHandler(context)
        } else {
            SpigotSpawnerPickBlockHandler(context)
        },
        HologramBlockHandler(holograms),
        HologramNatureHandler(holograms),
        if (Prerequisite.HAS_PAPER.isMet) {
            PaperHologramSupportHandler(holograms)
        } else {
            SpigotHologramSupportHandler(holograms)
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
