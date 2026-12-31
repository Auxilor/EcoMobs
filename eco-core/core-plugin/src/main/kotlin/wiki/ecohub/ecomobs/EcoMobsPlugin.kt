package wiki.ecohub.ecomobs

import org.bukkit.Material
import org.bukkit.entity.Mob
import org.bukkit.event.Listener
import org.bukkit.plugin.ServicePriority
import wiki.ecohub.config.ConfigYml
import wiki.ecohub.config.category.NativeConfigCategory
import wiki.ecohub.core.command.EcoCommand
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.core.plugin.startup.Prerequisite
import wiki.ecohub.ecomobs.api.EcoMobsApi
import wiki.ecohub.ecomobs.behaviours.integration.BehaviourSettingsLoader
import wiki.ecohub.ecomobs.behaviours.integration.PaperWaterTeleportHandler
import wiki.ecohub.ecomobs.behaviours.integration.SpigotWaterTeleportHandler
import wiki.ecohub.ecomobs.behaviours.integration.SunlightBurningHandler
import wiki.ecohub.ecomobs.behaviours.integration.WaterSensitivityHandler
import wiki.ecohub.ecomobs.behaviours.service.BehaviourSettings
import wiki.ecohub.ecomobs.categories.integration.CategoryLoader
import wiki.ecohub.ecomobs.categories.integration.CustomSpawningSettingsLoader
import wiki.ecohub.ecomobs.categories.model.CustomSpawningSettings
import wiki.ecohub.ecomobs.categories.service.CategoryService
import wiki.ecohub.ecomobs.categories.service.MobCategory
import wiki.ecohub.ecomobs.categories.service.spawning.SpawnPointGenerator
import wiki.ecohub.ecomobs.categories.service.spawning.SpawningContext
import wiki.ecohub.ecomobs.commands.CommandServices
import wiki.ecohub.ecomobs.commands.ecoMobsCommand
import wiki.ecohub.ecomobs.core.api.EcoMobsServices
import wiki.ecohub.ecomobs.core.error.LoadReport
import wiki.ecohub.ecomobs.core.event.BukkitEventDispatcher
import wiki.ecohub.ecomobs.core.registry.CategoryOptions
import wiki.ecohub.ecomobs.core.registry.ConfigDrivenRegistry
import wiki.ecohub.ecomobs.effectssystem.EffectsSystemRegistrations
import wiki.ecohub.ecomobs.eggs.integration.EggRegistrar
import wiki.ecohub.ecomobs.eggs.integration.SpawnEggHandler
import wiki.ecohub.ecomobs.eggs.ui.SpawnEggDisplay
import wiki.ecohub.ecomobs.goals.integration.GoalRegistrations
import wiki.ecohub.ecomobs.mobs.integration.ChunkHandler
import wiki.ecohub.ecomobs.mobs.integration.CustomEntityRegistrar
import wiki.ecohub.ecomobs.mobs.integration.DamageModifierHandler
import wiki.ecohub.ecomobs.mobs.integration.MobLoader
import wiki.ecohub.ecomobs.mobs.integration.MountHandler
import wiki.ecohub.ecomobs.mobs.integration.TopDamagerListener
import wiki.ecohub.ecomobs.mobs.integration.VanillaCompatibilityHandlers
import wiki.ecohub.ecomobs.mobs.integration.events.MobEvent
import wiki.ecohub.ecomobs.mobs.integration.events.MobEvents
import wiki.ecohub.ecomobs.mobs.integration.placeholders.MobPlaceholders
import wiki.ecohub.ecomobs.mobs.integration.thirdparty.IntegrationLevelledMobs
import wiki.ecohub.ecomobs.mobs.integration.thirdparty.IntegrationLibsDisguises
import wiki.ecohub.ecomobs.mobs.integration.thirdparty.IntegrationModel
import wiki.ecohub.ecomobs.mobs.service.EcoMob
import wiki.ecohub.ecomobs.mobs.service.MobRuntime
import wiki.ecohub.ecomobs.mobs.service.MobService
import wiki.ecohub.ecomobs.mobs.service.TopDamagerService
import wiki.ecohub.ecomobs.scheduled.integration.ScheduledSpawnHandler
import wiki.ecohub.ecomobs.scheduled.service.ScheduledSpawnService
import wiki.ecohub.ecomobs.scheduled.service.ScheduledSpawnState
import wiki.ecohub.ecomobs.scheduled.service.ScheduledSpawnStore
import wiki.ecohub.ecomobs.scheduled.service.ScheduledSpawner
import wiki.ecohub.ecomobs.spawners.integration.IntegrationCoreProtect
import wiki.ecohub.ecomobs.spawners.integration.SpawnerComponents
import wiki.ecohub.ecomobs.spawners.service.SpawnerOriginRules
import wiki.ecohub.ecomobs.spawners.service.SpawnerSettings
import wiki.ecohub.ecomobs.stacking.integration.StackHandler
import wiki.ecohub.ecomobs.stacking.service.MergeBudget
import wiki.ecohub.ecomobs.stacking.service.MobStackTicker
import wiki.ecohub.ecomobs.stacking.service.MobStacks
import wiki.ecohub.ecomobs.stacking.service.StackSettings
import wiki.ecohub.ecomobs.stages.integration.DamageStageHandler
import wiki.ecohub.ecomobs.stages.service.StageBindings
import wiki.ecohub.ecomobs.totems.integration.SpawnTotemHandler
import wiki.ecohub.game.block.Blocks
import wiki.ecohub.game.block.guard.guardBlocks
import wiki.ecohub.game.item.Items
import wiki.ecohub.provider.ExternalProviderLoader
import wiki.ecohub.provider.IntegrationInfo
import wiki.ecohub.provider.metrics.EcoMetricsChart
import wiki.ecohub.rules.holder.EntityProvidedHolder
import wiki.ecohub.rules.holder.registerSpecificHolderProvider
import wiki.ecohub.ui.display.DisplayModule
import java.util.logging.Level

/** Composition root: wiring only. */
@Suppress("TooManyFunctions")
class EcoMobsPlugin : EcoPlugin() {
    private val report = LoadReport().apply { quiet = true }
    private val events = BukkitEventDispatcher
    private val lookups = Lookups()

    @Volatile
    private lateinit var customSpawning: CustomSpawningSettings

    private val categoryRegistry = ConfigDrivenRegistry<MobCategory>(
        id = "category",
        directory = "categories",
        displayName = "categories",
        loader = CategoryLoader(
            SpawningContext(this, SpawnPointGenerator { customSpawning }, { customSpawning }, lookups::mobsIn)
        ),
        report = report,
        options = CategoryOptions(onBeforeReload = lookups::stopSpawning)
    )
    private val mobCategories: CategoryService = CategoryService(categoryRegistry)

    private val topDamagers = TopDamagerService { configYml.getInt("top-damager-places") }
    private val mobRegistry = ConfigDrivenRegistry<EcoMob>(
        id = "mob",
        directory = "mobs",
        displayName = "mobs",
        loader = MobLoader(
            categories = mobCategories,
            mobEvents = lookups::mobEvents,
            runtime = MobRuntime(this, topDamagers, MobPlaceholders(), events)
        ),
        report = report,
        options = CategoryOptions(onBeforeReload = lookups::unbindStages)
    )
    private val mobs: MobService = MobService(mobRegistry)
    private val mobEvents: MobEvents = MobEvents(mobs, events)
    private val stageBindings = StageBindings()

    private val behaviourSettings = BehaviourSettings()

    private val stackSettings: StackSettings = StackSettings(logger, lookups::isValidMob)
    private val mergeBudget = MergeBudget(stackSettings)
    private val spawnerSettings = SpawnerSettings(logger)
    private val mobStacks = MobStacks(stackSettings, mergeBudget, mobs, events) {
        SpawnerOriginRules(
            sunlightSpawnerMobsOnly = behaviourSettings.sunlightBurning.enabled &&
                behaviourSettings.sunlightSpawnerMobsOnly,
            spawnOneHit = spawnerSettings.spawnOneHit
        )
    }
    private val stackTicker = MobStackTicker(this, stackSettings, mergeBudget, mobStacks, mobs)

    private val spawners: SpawnerComponents = SpawnerComponents(this, spawnerSettings, mobs, events, mobStacks)

    private val schedules = ScheduledSpawnState(ScheduledSpawnStore(this))
    private val scheduledSpawner = ScheduledSpawner(this, mobs, schedules, events)
    private val scheduledSpawnHandler = ScheduledSpawnHandler(this, mobs, schedules)

    /** Keeps keys the default config lacks, as `spawner-animations` can hold any animation. */
    override fun createConfigYml(): ConfigYml = ConfigYml(this, false)

    override fun handleLoad() {
        GoalRegistrations(logger, topDamagers).registerAll()
        Items.registerProvider(spawners.items)
        Items.registerArgParser(spawners.argParser)
        Blocks.registerProvider(spawners.blocks)
        Blocks.registerArgParser(spawners.blockArgParser)
        EffectsSystemRegistrations(mobs, topDamagers).registerAll()
        schedules.load()
    }

    override fun handleEnable() {
        guardBlocks(onExplosion = spawners::survivesExplosion) { it.type == Material.SPAWNER }

        registerSpecificHolderProvider<Mob> { mob ->
            listOfNotNull(mobs.getMob(mob)?.entityHolder).map { holder ->
                EntityProvidedHolder(holder, mob)
            }
        }

        server.servicesManager.register(
            EcoMobsApi::class.java,
            EcoMobsServices(
                mobs = mobs,
                categories = mobCategories,
                spawners = spawners.service,
                stacks = mobStacks,
                schedules = ScheduledSpawnService(mobs, schedules)
            ),
            this,
            ServicePriority.Normal
        )
    }

    override fun loadConfigCategories(): List<NativeConfigCategory> = listOf(
        categoryRegistry,
        mobRegistry
    )

    override fun handleReload() {
        customSpawning = CustomSpawningSettingsLoader.load(configYml)
        mobCategories.startSpawning()

        CustomEntityRegistrar(this).register(mobs.getMobs())
        EggRegistrar(this).register(mobs.getMobs())
        mobs.getMobs().forEach { spawners.items.register(it.id) }
        stageBindings.bind(mobs.getMobs())
        schedules.retain(mobs.scheduled().flatMap { it.scheduledSpawn?.points.orEmpty() }.map { it.key }.toSet())

        spawners.reload(configYml)
        stackSettings.reload(configYml)
        BehaviourSettingsLoader(logger).reload(behaviourSettings, configYml)
        stackTicker.start()
        scheduledSpawner.start()
        spawners.refreshHolograms()

        if (!report.quiet) {
            logger.info(report.summary())
        }
        report.reset()
    }

    override fun handleAfterLoad() {
        report.quiet = false
    }

    override fun handleDisable() {
        runCatching {
            stackTicker.stop()
            scheduledSpawner.stop()
            spawners.stop()
        }.onFailure { exception ->
            logger.log(Level.SEVERE, "Could not clean up on disable", exception)
        }

        scheduledSpawnHandler.saveOnDisable()
    }

    override fun loadListeners(): List<Listener> = listOf(
        DamageModifierHandler(mobs, events),
        DamageStageHandler(mobs, topDamagers),
        MountHandler(mobs),
        VanillaCompatibilityHandlers(),
        SpawnEggHandler(this, mobs, events),
        SpawnTotemHandler(this, mobs, events),
        TopDamagerListener(mobs, topDamagers),
        WaterSensitivityHandler(behaviourSettings),
        SunlightBurningHandler(behaviourSettings),
        StackHandler(this, stackSettings, mobStacks, mobs, events),
        ChunkHandler(mobs),
        scheduledSpawnHandler
    ) + mobEvents.all() + spawners.listeners() + lookups.waterTeleportHandler()

    override fun loadDisplayModules(): List<DisplayModule> = listOf(
        SpawnEggDisplay(this, mobs),
        spawners.itemDisplay
    )

    override fun getExternalProviderLoaders(): List<ExternalProviderLoader> = listOf(
        @IntegrationInfo(description = "EcoMobs compatibility", category = "models")
        ExternalProviderLoader("LevelledMobs") { IntegrationLevelledMobs(mobs) },
        @IntegrationInfo(description = "EcoMobs models", category = "models")
        ExternalProviderLoader("ModelEngine") { IntegrationModel("model-engine", mobs) },
        @IntegrationInfo(description = "EcoMobs models", category = "models")
        ExternalProviderLoader("BetterModel") { IntegrationModel("better-model", mobs) },
        @IntegrationInfo(description = "EcoMobs disguises", category = "models")
        ExternalProviderLoader("LibsDisguises") { IntegrationLibsDisguises(mobs) },
        @IntegrationInfo(description = "Logs changes to EcoMobs spawners")
        ExternalProviderLoader("CoreProtect") { IntegrationCoreProtect(spawners.context) }
    )

    override fun loadPluginCommands(): List<EcoCommand> = listOf(
        ecoMobsCommand(CommandServices(this, mobs, schedules, spawners))
    )

    override fun getCustomCharts() = listOf(
        EcoMetricsChart.SingleLine("total_mobs") { mobRegistry.all().size },
        EcoMetricsChart.SingleLine("total_mob_categories") { categoryRegistry.all().size },
        EcoMetricsChart.SingleLine("total_particle_animations") { spawners.animations.shapes.values().size },
        EcoMetricsChart.SingleLine("placed_spawners") { spawners.placed.values.size },
        EcoMetricsChart.SingleLine("max_mobs_per_player") { configYml.getInt("max-mobs-per-player") }
    )

    /** Lookups and callbacks handed out before the services they read are declared. */
    private inner class Lookups {
        fun mobsIn(category: MobCategory): List<EcoMob> = mobs.inCategory(category)

        fun mobEvents(): List<MobEvent> = mobEvents.all()

        fun isValidMob(mobId: String): Boolean = spawners.attributes.isValidMob(mobId)

        fun stopSpawning() {
            mobCategories.stopSpawning()
        }

        fun unbindStages() {
            stageBindings.unbindAll()
        }

        /**
         * Paper's own events don't exist on Spigot, so a listener naming one can only be
         * registered on Paper; Spigot gets a workaround built from Bukkit's events instead.
         * So does Paper before 1.21.8, as older builds don't call the event for water.
         */
        fun waterTeleportHandler(): Listener =
            if (Prerequisite.HAS_PAPER.isMet && Prerequisite.hasVersion(major = 1, minor = 21, patch = 8).isMet) {
                PaperWaterTeleportHandler(behaviourSettings)
            } else {
                SpigotWaterTeleportHandler(behaviourSettings)
            }
    }
}
