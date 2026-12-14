package com.willfp.ecomobs

import com.willfp.ecomobs.api.EcoMobsApi
import com.willfp.ecomobs.behaviours.integration.BehaviourSettingsLoader
import com.willfp.ecomobs.behaviours.integration.PaperWaterTeleportHandler
import com.willfp.ecomobs.behaviours.integration.SpigotWaterTeleportHandler
import com.willfp.ecomobs.behaviours.integration.SunlightBurningHandler
import com.willfp.ecomobs.behaviours.integration.WaterSensitivityHandler
import com.willfp.ecomobs.behaviours.service.BehaviourSettings
import com.willfp.ecomobs.categories.integration.CategoryLoader
import com.willfp.ecomobs.categories.integration.CustomSpawningSettingsLoader
import com.willfp.ecomobs.categories.model.CustomSpawningSettings
import com.willfp.ecomobs.categories.service.CategoryService
import com.willfp.ecomobs.categories.service.MobCategory
import com.willfp.ecomobs.categories.service.spawning.SpawnPointGenerator
import com.willfp.ecomobs.categories.service.spawning.SpawningContext
import com.willfp.ecomobs.commands.CommandServices
import com.willfp.ecomobs.commands.ecoMobsCommand
import com.willfp.ecomobs.core.api.EcoMobsServices
import com.willfp.ecomobs.core.error.LoadReport
import com.willfp.ecomobs.core.event.BukkitEventDispatcher
import com.willfp.ecomobs.core.registry.CategoryOptions
import com.willfp.ecomobs.core.registry.ConfigDrivenRegistry
import com.willfp.ecomobs.eggs.integration.EggRegistrar
import com.willfp.ecomobs.eggs.integration.SpawnEggHandler
import com.willfp.ecomobs.eggs.ui.SpawnEggDisplay
import com.willfp.ecomobs.goals.integration.GoalRegistrations
import com.willfp.ecomobs.libreforge.LibreforgeRegistrations
import com.willfp.ecomobs.mobs.integration.ChunkHandler
import com.willfp.ecomobs.mobs.integration.CustomEntityRegistrar
import com.willfp.ecomobs.mobs.integration.DamageModifierHandler
import com.willfp.ecomobs.mobs.integration.MobLoader
import com.willfp.ecomobs.mobs.integration.MountHandler
import com.willfp.ecomobs.mobs.integration.TopDamagerListener
import com.willfp.ecomobs.mobs.integration.VanillaCompatibilityHandlers
import com.willfp.ecomobs.mobs.integration.events.MobEvent
import com.willfp.ecomobs.mobs.integration.events.MobEvents
import com.willfp.ecomobs.mobs.integration.placeholders.MobPlaceholders
import com.willfp.ecomobs.mobs.integration.thirdparty.IntegrationLevelledMobs
import com.willfp.ecomobs.mobs.integration.thirdparty.IntegrationLibsDisguises
import com.willfp.ecomobs.mobs.integration.thirdparty.IntegrationModel
import com.willfp.ecomobs.mobs.service.EcoMob
import com.willfp.ecomobs.mobs.service.MobRuntime
import com.willfp.ecomobs.mobs.service.MobService
import com.willfp.ecomobs.mobs.service.TopDamagerService
import com.willfp.ecomobs.scheduled.integration.ScheduledSpawnHandler
import com.willfp.ecomobs.scheduled.service.ScheduledSpawnService
import com.willfp.ecomobs.scheduled.service.ScheduledSpawnState
import com.willfp.ecomobs.scheduled.service.ScheduledSpawnStore
import com.willfp.ecomobs.scheduled.service.ScheduledSpawner
import com.willfp.ecomobs.spawners.integration.IntegrationCoreProtect
import com.willfp.ecomobs.spawners.integration.SpawnerComponents
import com.willfp.ecomobs.spawners.service.SpawnerOriginRules
import com.willfp.ecomobs.spawners.service.SpawnerSettings
import com.willfp.ecomobs.stacking.integration.StackHandler
import com.willfp.ecomobs.stacking.service.MergeBudget
import com.willfp.ecomobs.stacking.service.MobStackTicker
import com.willfp.ecomobs.stacking.service.MobStacks
import com.willfp.ecomobs.stacking.service.StackSettings
import com.willfp.ecomobs.stages.integration.DamageStageHandler
import com.willfp.ecomobs.stages.service.StageBindings
import com.willfp.ecomobs.totems.integration.SpawnTotemHandler
import java.util.logging.Level
import org.bukkit.Material
import org.bukkit.entity.Mob
import org.bukkit.event.Listener
import org.bukkit.plugin.ServicePriority
import wiki.ecohub.config.category.NativeConfigCategory
import wiki.ecohub.core.command.EcoCommand
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.core.plugin.startup.Prerequisite
import wiki.ecohub.game.block.guard.guardBlocks
import wiki.ecohub.game.item.Items
import wiki.ecohub.provider.ExternalProviderLoader
import wiki.ecohub.provider.metrics.EcoMetricsChart
import wiki.ecohub.rules.holder.EntityProvidedHolder
import wiki.ecohub.rules.holder.registerSpecificHolderProvider
import wiki.ecohub.ui.display.DisplayModule

/** Composition root: wiring only. */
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

    private val stackSettings = StackSettings()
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

    private val spawners = SpawnerComponents(this, spawnerSettings, mobs, events, mobStacks)

    private val schedules = ScheduledSpawnState(ScheduledSpawnStore(this))
    private val scheduledSpawner = ScheduledSpawner(this, mobs, schedules, events)
    private val scheduledSpawnHandler = ScheduledSpawnHandler(this, mobs, schedules)

    override fun handleLoad() {
        GoalRegistrations(logger, topDamagers).registerAll()
        Items.registerProvider(spawners.items)
        LibreforgeRegistrations(mobs, topDamagers).registerAll()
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
        ExternalProviderLoader("LevelledMobs") { IntegrationLevelledMobs(mobs) },
        ExternalProviderLoader("ModelEngine") { IntegrationModel("model-engine", mobs) },
        ExternalProviderLoader("BetterModel") { IntegrationModel("better-model", mobs) },
        ExternalProviderLoader("LibsDisguises") { IntegrationLibsDisguises(mobs) },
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

        fun stopSpawning() {
            mobCategories.stopSpawning()
        }

        fun unbindStages() {
            stageBindings.unbindAll()
        }

        /**
         * Paper's own events don't exist on Spigot, so a listener naming one can only be
         * registered on Paper; Spigot gets a workaround built from Bukkit's events instead.
         */
        fun waterTeleportHandler(): Listener =
            if (Prerequisite.HAS_PAPER.isMet) {
                PaperWaterTeleportHandler(behaviourSettings)
            } else {
                SpigotWaterTeleportHandler(behaviourSettings)
            }
    }
}
