package com.willfp.ecomobs.api.mob

import com.willfp.ecomobs.api.stage.DamageStage
import org.bukkit.entity.Mob
import org.bukkit.entity.Player

/** A spawned mob, alive in the world. */
interface LivingMob {
    val mob: EcoMob

    val entity: Mob

    val isAlive: Boolean

    val displayName: String

    /** Ticks left until removed due to lifespan. */
    val ticksLeft: Int

    /** The current damage stage, or null if the mob does not use stages. */
    val damageStage: DamageStage?

    /** The 1-based position of the current damage stage. Zero if the mob does not use stages. */
    val damageStageNumber: Int

    /** Progress through the current damage stage, from 0 to 1. */
    val damageStageProgress: Double

    /** What is left of the current stage, in whatever its mode counts. Zero without stages. */
    val stageRemaining: Double

    /** Kill the mob, giving its drops to [player], or dropping them with no player. */
    fun kill(player: Player?, removeTracking: Boolean = true)

    /** Despawn the mob, firing the despawn event. */
    fun despawn()
}
