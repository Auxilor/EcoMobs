package com.willfp.ecomobs.mobs.service

import com.willfp.ecomobs.categories.service.MobCategory
import com.willfp.ecomobs.eggs.service.SpawnEgg
import com.willfp.ecomobs.mobs.integration.events.MobEvent
import com.willfp.ecomobs.scheduled.service.ScheduledSpawn
import com.willfp.ecomobs.stages.service.DamageStage
import com.willfp.ecomobs.totems.service.SpawnTotemOptions
import org.bukkit.event.entity.EntityDamageEvent.DamageCause
import org.bukkit.inventory.EquipmentSlot
import wiki.ecohub.config.Config
import wiki.ecohub.game.entity.ai.EntityGoal
import wiki.ecohub.game.entity.ai.TargetGoal
import wiki.ecohub.game.entity.lookup.TestableEntity
import wiki.ecohub.game.item.lookup.TestableItem
import wiki.ecohub.rules.chain.Chain
import wiki.ecohub.rules.effect.EffectList

/** Everything a mob's config file says, parsed. */
class MobDefinition(
    val id: String,
    val body: MobBody,
    val combat: MobCombat,
    val drops: MobDrops,
    val behaviour: MobBehaviour,
    val spawning: MobSpawning
)

/** What the mob is built from and how it looks. */
class MobBody(
    val baseMob: TestableEntity,
    /** The first token of the mob lookup string, e.g. "zombie" from "zombie attack-damage:90". */
    val baseMobId: String,
    /** Whether the mob lookup string asks for a baby, e.g. "zombie baby". */
    val isBabyByConfig: Boolean,
    val rawDisplayName: String,
    val equipment: Map<EquipmentSlot, TestableItem?>,
    val ai: MobAi
)

/** The goals the mob is given on spawn. */
class MobAi(
    val clearsGoals: Boolean,
    val targetGoals: List<ConfiguredGoal<TargetGoal<*>>>,
    val entityGoals: List<ConfiguredGoal<EntityGoal<*>>>
)

/** How the mob takes damage. */
class MobCombat(
    val canMount: Boolean,
    val damageModifiers: Map<DamageCause, Double>,
    val damageStages: List<DamageStage>,
    val bossBar: BossBarOptions?
)

/** The effects the mob runs. */
class MobBehaviour(
    val eventEffects: Map<MobEvent, Chain>,
    val permanentEffects: EffectList,
    /** The `integrations` section, read by third-party integrations. */
    val integrations: Config
)

/** Where the mob comes from and how long it lasts. */
class MobSpawning(
    val category: MobCategory,
    /** In ticks, [Int.MAX_VALUE] for no limit. */
    val lifespan: Int,
    val spawnEgg: SpawnEgg?,
    val totem: SpawnTotemOptions?,
    val scheduled: ScheduledSpawn?
)
