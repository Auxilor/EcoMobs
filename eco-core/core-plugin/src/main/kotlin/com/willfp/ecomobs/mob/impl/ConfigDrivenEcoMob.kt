package com.willfp.ecomobs.mob.impl

import com.willfp.eco.core.config.interfaces.Config
import com.willfp.eco.core.entities.CustomEntity
import com.willfp.eco.core.entities.Entities
import com.willfp.eco.core.entities.ai.EntityGoals
import com.willfp.eco.core.entities.ai.TargetGoals
import com.willfp.eco.core.entities.controller
import com.willfp.eco.core.entities.impl.EmptyTestableEntity
import com.willfp.eco.core.fast.fast
import com.willfp.eco.core.items.CustomItem
import com.willfp.eco.core.items.Items
import com.willfp.eco.core.recipe.Recipes
import com.willfp.eco.core.recipe.parts.EmptyTestableItem
import com.willfp.eco.core.recipe.recipes.CraftingRecipe
import com.willfp.eco.util.namespacedKeyOf
import com.willfp.eco.util.safeNamespacedKeyOf
import com.willfp.eco.util.toComponent
import com.willfp.ecomobs.EcoMobsPlugin
import com.willfp.ecomobs.category.MobCategories
import com.willfp.ecomobs.category.MobCategory
import com.willfp.ecomobs.category.impl.UncategorisedMobCategory
import com.willfp.ecomobs.config.ConfigViolationException
import com.willfp.ecomobs.config.filterNotNullValues
import com.willfp.ecomobs.config.ifTrue
import com.willfp.ecomobs.config.toConfigKey
import com.willfp.ecomobs.config.validate
import com.willfp.ecomobs.config.validateNotNull
import com.willfp.ecomobs.display.BaseItem
import com.willfp.ecomobs.event.EcoMobDropsEvent
import com.willfp.ecomobs.event.EcoMobPreSpawnEvent
import com.willfp.ecomobs.event.EcoMobSpawnEvent
import com.willfp.ecomobs.integrations.MobIntegration
import com.willfp.ecomobs.mob.ConfiguredGoal
import com.willfp.ecomobs.mob.EcoMob
import com.willfp.ecomobs.mob.EcoMobs
import com.willfp.ecomobs.mob.LivingMob
import com.willfp.ecomobs.mob.SpawnReason
import com.willfp.ecomobs.mob.SpawnTotem
import com.willfp.ecomobs.mob.SpawnTotemOptions
import com.willfp.ecomobs.mob.addGoal
import com.willfp.ecomobs.mob.event.MobEvent
import com.willfp.ecomobs.mob.event.MobEvents
import com.willfp.ecomobs.mob.options.BossBarOptions
import com.willfp.ecomobs.mob.options.Drop
import com.willfp.ecomobs.mob.options.MobDrops
import com.willfp.ecomobs.mob.options.ScheduledSpawn
import com.willfp.ecomobs.mob.options.SpawnEgg
import com.willfp.ecomobs.mob.options.ecoMobEgg
import com.willfp.ecomobs.mob.stage.toDamageStage
import com.willfp.ecomobs.plugin
import com.willfp.ecomobs.spawner.SpawnerItems
import com.willfp.ecomobs.tick.TickHandlerBossBar
import com.willfp.ecomobs.tick.TickHandlerDamageStages
import com.willfp.ecomobs.tick.TickHandlerDisplayName
import com.willfp.ecomobs.tick.TickHandlerLifespan
import com.willfp.libreforge.ConfigViolation
import com.willfp.libreforge.Holder
import com.willfp.libreforge.ViolationContext
import com.willfp.libreforge.conditions.ConditionList
import com.willfp.libreforge.conditions.Conditions
import com.willfp.libreforge.conditions.emptyConditionList
import com.willfp.libreforge.effects.EffectList
import com.willfp.libreforge.effects.Effects
import com.willfp.libreforge.enumValueOfOrNull
import com.willfp.libreforge.triggers.DispatchedTrigger
import net.kyori.adventure.bossbar.BossBar
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.entity.Mob
import org.bukkit.entity.Player
import org.bukkit.event.entity.EntityDamageEvent.DamageCause
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.persistence.PersistentDataType
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

val mobKey = namespacedKeyOf("ecomobs", "mob")

internal class ConfigDrivenEcoMob(
    override val id: String,
    private val config: Config,
    private val context: ViolationContext
) : EcoMob {
    // Concurrent: mobs are spawned, restored and removed from every region thread.
    private val trackedMobs = ConcurrentHashMap<UUID, LivingMob>()

    private val onSpawnActions = mutableListOf<(LivingMobImpl) -> Unit>()

    val mob = Entities.lookup(config.getString("mob"))
        .validate { it !is EmptyTestableEntity }
        .unwrap {
            ConfigViolation(
                "mob",
                "Invalid mob",
            )
        }

    /** The first token of the mob lookup string, e.g. "zombie" from "zombie attack-damage:90". */
    val baseMobId: String = config.getString("mob").split(" ").first()

    /** Whether the mob lookup string asks for a baby, e.g. "zombie baby". */
    val isBabyByConfig: Boolean = config.getString("mob").split(" ").any { it.equals("baby", ignoreCase = true) }

    override val category: MobCategory = if (config.has("category")) {
        MobCategories[config.getString("category")]
            .validateNotNull(
                ConfigViolation(
                    "category",
                    "Invalid category"
                )
            )
    } else {
        UncategorisedMobCategory
    }

    val equipment = EquipmentSlot.values().associateWith {
        config.getStringOrNull("equipment.${it.toConfigKey()}")
            ?.let { lookup -> Items.lookup(lookup) }
    }.onSpawn {
        for ((slot, item) in it) {
            @Suppress("UNNECESSARY_SAFE_CALL")
            this.entity.equipment?.setItem(slot, item?.item)
        }
    }

    val isOverridingAI = config.getBool("custom-ai.clear")

    val targetGoals = config.getSubsections("custom-ai.target-goals").mapNotNull {
        val key = safeNamespacedKeyOf(it.getString("key")) ?: throw ConfigViolationException(
            ConfigViolation(
                "key",
                "Invalid goal key"
            )
        ) { ctx ->
            ctx.with("target goals")
        }

        val deserializer = TargetGoals.getByKey(key) ?: throw ConfigViolationException(
            ConfigViolation(
                "key",
                "Invalid target goal"
            )
        ) { ctx ->
            ctx.with("target goals")
        }

        val goal = deserializer.deserialize(it.getSubsection("args")) ?: throw ConfigViolationException(
            ConfigViolation(
                "args",
                "Invalid target goal args"
            )
        ) { ctx ->
            ctx.with("target goals").with(deserializer.key.toString())
        }

        ConfiguredGoal(it.getInt("priority"), goal) {
            deserializer.deserialize(it.getSubsection("args"))
        }
    }

    val entityGoals = config.getSubsections("custom-ai.entity-goals").mapNotNull {
        val key = safeNamespacedKeyOf(it.getString("key")) ?: throw ConfigViolationException(
            ConfigViolation(
                "key",
                "Invalid goal key"
            )
        ) { ctx ->
            ctx.with("entity goals")
        }

        val deserializer = EntityGoals.getByKey(key) ?: throw ConfigViolationException(
            ConfigViolation(
                "key",
                "Invalid entity goal"
            )
        ) { ctx ->
            ctx.with("entity goals")
        }

        val goal = deserializer.deserialize(it.getSubsection("args")) ?: throw ConfigViolationException(
            ConfigViolation(
                "args",
                "Invalid entity goal args"
            )
        ) { ctx ->
            ctx.with("entity goals").with(deserializer.key.toString())
        }

        ConfiguredGoal(it.getInt("priority"), goal) {
            deserializer.deserialize(it.getSubsection("args"))
        }
    }

    val eventEffects = MobEvents.associateWith {
        Effects.compileChain(
            config.getSubsections("effects.${it.configKey}"),
            context.with("effects").with(it.configKey)
        )
    }.filterNotNullValues().filterValues { it.isNotEmpty() }

    override val rawDisplayName = config.getString("display-name")

    override val lifespan = config.getInt("lifespan")
        .let { if (it < 1) Int.MAX_VALUE else it * 20 }

    override val damageStages = config.getSubsection("damage-stages")
        .getKeys(false)
        .mapNotNull { it.toIntOrNull() }
        .sorted()
        .map { config.getSubsection("damage-stages.$it").toDamageStage(it, context) }

    override val canMount = config.getBool("defence.can-mount")

    val damageModifiers = DamageCause.values().associateWith {
        config.getDoubleOrNull("defence.damage-modifiers.${it.name.lowercase()}") ?: 1.0
    }

    val bossBarOptions = config.getBool("boss-bar.enabled")
        .ifTrue {
            val barColor = enumValueOfOrNull<BossBar.Color>(config.getString("boss-bar.color").uppercase())
                .validateNotNull(
                    ConfigViolation(
                        "boss-bar.color",
                        "Invalid boss bar color"
                    )
                )

            val barStyle = enumValueOfOrNull<BossBar.Overlay>(config.getString("boss-bar.style").uppercase())
                .validateNotNull(
                    ConfigViolation(
                        "boss-bar.style",
                        "Invalid boss bar style"
                    )
                )

            val barRadius = config.getDouble("boss-bar.radius")
                .validate { it > 0 }
                .unwrap {
                    ConfigViolation(
                        "boss-bar.radius",
                        "Boss bar radius must be greater than 0"
                    )
                }

            BossBarOptions(
                barColor,
                barStyle,
                barRadius
            )
        }
        .onSpawn {
            val bar = BossBar.bossBar(
                rawDisplayName.toComponent(),
                1f,
                it.color,
                it.style
            )

            this.addTickHandler(TickHandlerBossBar(bar, it))
        }

    val drops = MobDrops(
        config.getInt("drops.experience"),
        config.getSubsections("drops.items").map { dropConfig ->
            val items = dropConfig.getStrings("items")
                .map { lookup -> Items.lookup(lookup) }
                .filterNot { item -> item is EmptyTestableItem }

            val chance = dropConfig.getDouble("chance")

            Drop(chance, items)
        }
    )

    override val spawnEgg = config.getBool("spawn.egg.enabled").ifTrue {
        val conditions = Conditions.compile(
            config.getSubsections("spawn.egg.conditions"),
            context.with("spawn egg conditions")
        )

        val name = config.getString("spawn.egg.name")
        val lore = config.getStrings("spawn.egg.lore")

        val item = Items.lookup(config.getString("spawn.egg.item")).item.apply {
            this.fast().ecoMobEgg = this@ConfigDrivenEcoMob
        }

        CustomItem(
            plugin.createNamespacedKey("${this.id}_spawn_egg"),
            {
                it.fast().ecoMobEgg == this@ConfigDrivenEcoMob
            },
            item
        ).register()

        val recipe: CraftingRecipe? = config.getBool("spawn.egg.craftable")
            .takeIf { it }
            ?.let {
                val recipeStrings = config.getStrings("spawn.egg.recipe")
                if (recipeStrings.isEmpty()) return@let null

                Recipes.createAndRegisterRecipe(
                    plugin,
                    "${id}_spawn_egg",
                    item,
                    recipeStrings,
                    config.getStringOrNull("spawn.egg.recipe-permission"),
                    config.getBool("spawn.egg.shapeless")
                )
            }

        SpawnEgg(
            this,
            conditions,
            BaseItem(
                item,
                name,
                lore
            )
        )
    }

    override val totemOptions = config.getBool("spawn.totem.enabled").ifTrue {
        val conditions = Conditions.compile(
            config.getSubsections("spawn.totem.conditions"),
            context.with("spawn totem conditions")
        )

        val top = Items.lookup(config.getString("spawn.totem.top"))
        val middle = Items.lookup(config.getString("spawn.totem.middle"))
        val bottom = Items.lookup(config.getString("spawn.totem.bottom"))

        SpawnTotemOptions(
            conditions,
            SpawnTotem(
                top.item.type,
                middle.item.type,
                bottom.item.type
            )
        )
    }

    override val scheduledSpawn = config.getBool("spawn.scheduled.enabled").ifTrue {
        ScheduledSpawn.parse(id, config, context)
    }

    override val customEntity = CustomEntity(
        plugin.createNamespacedKey(this.id),
        { (it as? Mob)?.ecoMob == this }
    ) {
        this.spawn(it, SpawnReason.COMMAND)?.entity
    }.apply { register() }

    override val entityHolder = object : Holder {
        override val id = plugin.createNamespacedKey(getID())

        override val effects: EffectList = Effects.compile(
            config.getSubsections("effects.permanent-effects"),
            context.with("effects").with("permanent effects")
        )

        override val conditions = emptyConditionList()
    }

    /*
    ----------
     */

    private inline fun <T : Any> T?.onSpawn(crossinline block: LivingMobImpl.(T) -> Unit) {
        if (this != null) {
            onSpawnActions += { it.block(this) }
        }
    }

    /*
    ----------
     */

    override fun getIntegrationConfig(integration: MobIntegration): Config {
        return config.getSubsection("integrations.${integration.configKey}")
    }

    override fun getDamageModifier(cause: DamageCause): Double {
        return damageModifiers[cause] ?: 1.0
    }

    override fun onRegister() {
        // Every mob can be put in a spawner, so the spawner item exists for all of them.
        SpawnerItems.register(this.id)

        // Bound per mob type, not per spawned mob: a mode that feeds on something other
        // than damage finds the mobs it applies to when the progress lands.
        for (stage in damageStages) {
            stage.mode.bind(this, stage)
        }
    }

    override fun onRemove() {
        for (stage in damageStages) {
            stage.mode.unbind()
        }
    }

    override fun canPlayerSpawn(player: Player, spawnReason: SpawnReason, location: Location): Boolean {
        if (spawnReason == SpawnReason.NATURAL) {
            throw IllegalArgumentException("Players cannot spawn mobs naturally")
        }

        return true
    }

    override fun spawnDrops(location: Location, player: Player?) {
        val dropsEvent = EcoMobDropsEvent(this, location, player, drops.roll(player), drops.experience)
        Bukkit.getPluginManager().callEvent(dropsEvent)

        if (dropsEvent.isCancelled) {
            return
        }

        drops.give(location, player, dropsEvent.drops, dropsEvent.experience)
    }

    override fun hasEffects(event: MobEvent) = event in eventEffects

    override fun handleEvent(event: MobEvent, trigger: DispatchedTrigger) {
        eventEffects[event]?.trigger(trigger)
    }

    override fun getLivingMob(mob: Mob): LivingMob? {
        // Restore mobs that missed their load event, e.g. chunks loaded before the plugin enabled.
        return getLivingMob(mob.uniqueId) ?: if (!mob.isDead && mob.ecoMob == this) restore(mob) else null
    }

    override fun getLivingMob(uuid: UUID): LivingMob? {
        return trackedMobs[uuid]
    }

    override val livingMobs: Collection<LivingMob>
        get() = trackedMobs.values.toList()

    override fun spawn(location: Location, reason: SpawnReason): LivingMob? {
        // Call bukkit event
        val preSpawnEvent = EcoMobPreSpawnEvent(this, reason)
        Bukkit.getPluginManager().callEvent(preSpawnEvent)

        if (preSpawnEvent.isCancelled) {
            return null
        }

        // Spawn bukkit mob
        val spawned = mob.spawn(location)
        val entity = spawned as? Mob ?: run {
            spawned.remove()
            throw IllegalStateException("Base entity must be a mob!")
        }

        return if (entity.isValid) {
            startTracking(entity, reason)
        } else {
            entity.remove()
            null
        }
    }

    private fun startTracking(entity: Mob, reason: SpawnReason): LivingMob {
        // Mark as custom mob
        entity.ecoMob = this

        val livingMob = createLivingMob(entity)

        livingMob.stageTracker?.start()

        // Call spawn event
        val spawnEvent = EcoMobSpawnEvent(livingMob, reason)
        Bukkit.getPluginManager().callEvent(spawnEvent)

        // Track mob and start ticking
        trackedMobs[entity.uniqueId] = livingMob
        livingMob.startTicking()
        return livingMob
    }

    /**
     * Resume a mob whose entity was loaded back in, e.g. after its chunk unloaded.
     */
    fun restore(entity: Mob): LivingMob {
        val existing = trackedMobs[entity.uniqueId] as? LivingMobImpl

        if (existing != null) {
            if (existing.entity === entity) {
                return existing
            }

            // Tracking outlived the old entity, e.g. an unload was missed.
            existing.unload()
        }

        val livingMob = createLivingMob(entity)
        livingMob.loadState()

        // Two region threads can reach here for the same entity, e.g. a chunk load on
        // one side of a region border and a nearby-mob lookup on the other. The loser
        // drops its instance rather than leaving a second ticker on the same mob.
        val raced = trackedMobs.putIfAbsent(entity.uniqueId, livingMob)

        if (raced != null) {
            return raced
        }

        livingMob.startTicking()
        return livingMob
    }

    private fun createLivingMob(entity: Mob): LivingMobImpl {
        // Set custom AI
        val controller = entity.controller

        if (isOverridingAI) {
            controller.clearAllGoals()
        }

        for (goal in targetGoals) {
            controller.addGoal(goal)
        }

        for (goal in entityGoals) {
            controller.addGoal(goal)
        }

        // Create living mob
        lateinit var livingMob: LivingMobImpl
        livingMob = LivingMobImpl(this, entity) {
            // Only remove this instance, in case the mob has since been restored.
            trackedMobs.remove(entity.uniqueId, livingMob)
        }

        // Run on-spawn actions
        for (action in onSpawnActions) {
            action(livingMob)
        }

        // Apply category
        category.applyToMob(livingMob)

        // Add base tickets
        livingMob.addTickHandler(TickHandlerDisplayName())
        livingMob.addTickHandler(TickHandlerLifespan())

        if (usesDamageStages) {
            livingMob.addTickHandler(TickHandlerDamageStages())
        }

        return livingMob
    }
}

/**
 * The ID of the EcoMob this mob is, without looking it up.
 *
 * Everything that only has to tell two mobs apart - stacking above all, which asks per
 * mob per candidate - uses this rather than [ecoMob], as resolving the ID to its EcoMob
 * is the expensive half and tells those callers nothing they need.
 */
val Mob.ecoMobId: String?
    get() = persistentDataContainer.get(mobKey, PersistentDataType.STRING)

var Mob.ecoMob: EcoMob?
    get() = ecoMobId?.let { EcoMobs[it] }
    internal set(value) {
        if (value == null) {
            persistentDataContainer.remove(mobKey)
            return
        }

        persistentDataContainer.set(mobKey, PersistentDataType.STRING, value.id)
    }
