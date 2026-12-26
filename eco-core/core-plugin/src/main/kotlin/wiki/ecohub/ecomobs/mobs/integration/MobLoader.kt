package wiki.ecohub.ecomobs.mobs.integration

import wiki.ecohub.ecomobs.categories.service.CategoryService
import wiki.ecohub.ecomobs.categories.service.MobCategory
import wiki.ecohub.ecomobs.categories.service.UncategorisedMobCategory
import wiki.ecohub.ecomobs.core.error.LoadContext
import wiki.ecohub.ecomobs.core.registry.ConfigLoader
import wiki.ecohub.ecomobs.eggs.integration.SpawnEggLoader
import wiki.ecohub.ecomobs.mobs.integration.events.MobEvent
import wiki.ecohub.ecomobs.mobs.service.BossBarOptions
import wiki.ecohub.ecomobs.mobs.service.Drop
import wiki.ecohub.ecomobs.mobs.service.EcoMob
import wiki.ecohub.ecomobs.mobs.service.MobBehaviour
import wiki.ecohub.ecomobs.mobs.service.MobBody
import wiki.ecohub.ecomobs.mobs.service.MobCombat
import wiki.ecohub.ecomobs.mobs.service.MobDefinition
import wiki.ecohub.ecomobs.mobs.service.MobDrops
import wiki.ecohub.ecomobs.mobs.service.MobRuntime
import wiki.ecohub.ecomobs.mobs.service.MobSpawning
import wiki.ecohub.ecomobs.scheduled.integration.ScheduledSpawnLoader
import wiki.ecohub.ecomobs.stages.integration.DamageStageLoader
import wiki.ecohub.ecomobs.totems.integration.SpawnTotemLoader
import org.bukkit.event.entity.EntityDamageEvent.DamageCause
import org.bukkit.inventory.EquipmentSlot
import wiki.ecohub.config.Config
import wiki.ecohub.game.entity.Entities
import wiki.ecohub.game.entity.lookup.EmptyTestableEntity
import wiki.ecohub.game.item.Items
import wiki.ecohub.game.item.lookup.EmptyTestableItem
import wiki.ecohub.rules.effect.Effects
import wiki.ecohub.ui.display.bossbar.bossBarColorOf
import wiki.ecohub.ui.display.bossbar.bossBarOverlayOf

/** Reads one file in the `mobs` folder. */
class MobLoader(
    private val categories: CategoryService,
    private val mobEvents: () -> List<MobEvent>,
    private val runtime: MobRuntime
) : ConfigLoader<EcoMob> {
    /**
     * Each part is only read once the one before it is valid, so a broken file reports
     * its first problem rather than every knock-on one.
     */
    override fun load(id: String, config: Config, context: LoadContext): EcoMob? {
        val body = loadBody(config, context)
        val combat = body?.let { loadCombat(config, context) }
        val spawning = combat?.let { loadSpawning(id, config, context) }

        if (body == null || combat == null || spawning == null) {
            return null
        }

        val definition = MobDefinition(
            id = id,
            body = body,
            combat = combat,
            drops = loadDrops(config),
            behaviour = loadBehaviour(config, context),
            spawning = spawning
        )

        return EcoMob(definition, runtime)
    }

    private fun loadBody(config: Config, context: LoadContext): MobBody? {
        val lookup = config.getString("mob")
        val baseMob = context.required(
            value = Entities.lookup(lookup).takeUnless { it is EmptyTestableEntity },
            param = "mob",
            message = "Invalid mob"
        )
        val ai = baseMob?.let { MobAiLoader.load(config, context) }

        return if (baseMob == null || ai == null) {
            null
        } else {
            MobBody(
                baseMob = baseMob,
                baseMobId = lookup.split(" ").first(),
                isBabyByConfig = lookup.split(" ").any { it.equals("baby", ignoreCase = true) },
                rawDisplayName = config.getString("display-name"),
                equipment = EquipmentSlot.entries.associateWith { slot ->
                    config.getStringOrNull("equipment.${slot.configKey()}")?.let { Items.lookup(it) }
                },
                ai = ai
            )
        }
    }

    private fun loadCombat(config: Config, context: LoadContext): MobCombat? {
        val damageStages = DamageStageLoader.load(config, context)
        val hasBossBar = config.getBool("boss-bar.enabled")
        val bossBar = if (damageStages != null && hasBossBar) loadBossBar(config, context) else null

        return if (damageStages == null || hasBossBar && bossBar == null) {
            null
        } else {
            MobCombat(
                canMount = config.getBool("defence.can-mount"),
                damageModifiers = DamageCause.entries.associateWith {
                    config.getDoubleOrNull("defence.damage-modifiers.${it.name.lowercase()}") ?: 1.0
                },
                damageStages = damageStages,
                bossBar = bossBar
            )
        }
    }

    private fun loadBossBar(config: Config, context: LoadContext): BossBarOptions? {
        val color = bossBarColorOf(config.getString("boss-bar.color"))
        val style = bossBarOverlayOf(config.getString("boss-bar.style"))
        val radius = config.getDouble("boss-bar.radius")

        return when {
            color == null -> context.required(
                value = null,
                param = "boss-bar.color",
                message = "Invalid boss bar color"
            )
            style == null -> context.required(
                value = null,
                param = "boss-bar.style",
                message = "Invalid boss bar style"
            )
            radius <= 0 -> context.required(
                value = null,
                param = "boss-bar.radius",
                message = "Boss bar radius must be greater than 0"
            )
            else -> BossBarOptions(color, style, radius)
        }
    }

    private fun loadDrops(config: Config): MobDrops = MobDrops(
        config.getInt("drops.experience"),
        config.getSubsections("drops.items").map { dropConfig ->
            Drop(
                dropConfig.getDouble("chance"),
                dropConfig.getStrings("items")
                    .map { Items.lookup(it) }
                    .filterNot { it is EmptyTestableItem }
            )
        }
    )

    private fun loadBehaviour(config: Config, context: LoadContext): MobBehaviour {
        val effectsContext = context.violationContext.with("effects")

        return MobBehaviour(
            eventEffects = mobEvents().mapNotNull { event ->
                Effects.compileChain(
                    config.getSubsections("effects.${event.configKey}"),
                    effectsContext.with(event.configKey)
                )?.takeIf { it.isNotEmpty() }?.let { event to it }
            }.toMap(),
            permanentEffects = Effects.compile(
                config.getSubsections("effects.permanent-effects"),
                effectsContext.with("permanent effects")
            ),
            integrations = config.getSubsection("integrations")
        )
    }

    private fun loadSpawning(id: String, config: Config, context: LoadContext): MobSpawning? {
        val category: MobCategory = if (config.has("category")) {
            categories.getCategory(config.getString("category"))
                ?: return context.required(value = null, param = "category", message = "Invalid category")
        } else {
            UncategorisedMobCategory
        }

        return MobSpawning(
            category = category,
            lifespan = config.getInt("lifespan").let { if (it < 1) Int.MAX_VALUE else it * TICKS_PER_SECOND },
            spawnEgg = SpawnEggLoader.load(id, config, context),
            totem = SpawnTotemLoader.load(config, context),
            scheduled = ScheduledSpawnLoader.load(id, config, context)
        )
    }

    private fun EquipmentSlot.configKey(): String = name.lowercase().replace(oldValue = "_", newValue = "-")

    private companion object {
        const val TICKS_PER_SECOND = 20
    }
}
