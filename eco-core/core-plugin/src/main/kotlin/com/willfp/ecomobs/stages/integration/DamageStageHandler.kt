package com.willfp.ecomobs.stages.integration

import com.willfp.ecomobs.mobs.service.TopDamagerService
import com.willfp.ecomobs.mobs.service.MobService
import com.willfp.ecomobs.mobs.service.LivingMob
import com.willfp.ecomobs.core.combat.attributedPlayer
import com.willfp.ecomobs.stages.service.DamageResponse
import org.bukkit.entity.Mob
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageEvent
import org.bukkit.event.entity.EntityDamageEvent.DamageModifier

@Suppress("DEPRECATION")
private val reductionModifiers = listOf(
    DamageModifier.ARMOR,
    DamageModifier.RESISTANCE,
    DamageModifier.MAGIC,
    DamageModifier.ABSORPTION,
    DamageModifier.BLOCKING
)

/** Turns damage on a staged mob into progress through its stages. */
class DamageStageHandler(
    private val mobs: MobService,
    private val topDamagers: TopDamagerService
) : Listener {
    // HIGH, so that finalDamage already includes the plugin's own damage modifiers,
    // vanilla armour, and other plugins' edits.
    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    fun handle(event: EntityDamageEvent) {
        val bukkitMob = event.entity as? Mob ?: return
        val living = mobs.getLivingMob(bukkitMob) ?: return
        val tracker = living.stageTracker ?: return

        val player = event.attributedPlayer()

        // A finished tracker takes the killing blow whatever its last stage's mode says,
        // so the mode is only asked while there is still a stage left to drain.
        val response = if (tracker.isFinished) {
            DamageResponse.Drain(event.finalDamage)
        } else {
            tracker.stage.mode.respondTo(event, player)
        }

        when (response) {
            is DamageResponse.Block -> {
                event.isCancelled = true
                return
            }

            is DamageResponse.Ignore -> {
                // Not cancelled: the hurt animation, knockback, and vanilla
                // invulnerability ticks all still apply on a zero-damage event.
                event.damage = 0.0
                return
            }

            is DamageResponse.Drain -> {
                drain(event, living, player, response.amount)
            }
        }
    }

    private fun drain(
        event: EntityDamageEvent,
        living: LivingMob,
        player: Player?,
        cost: Double
    ) {
        val bukkitMob = living.entity
        val tracker = living.stageTracker ?: return

        if (player != null) {
            topDamagers.credit(bukkitMob, player, cost)
        }

        if (tracker.consume(cost, player)) {
            // Zero the reductions so exactly the remaining health lands. Never use overkill
            // damage here - other plugins read this value.
            @Suppress("DEPRECATION")
            for (reduction in reductionModifiers) {
                if (event.isApplicable(reduction)) {
                    event.setDamage(reduction, 0.0)
                }
            }

            event.damage = bukkitMob.health
        } else {
            // Not cancelled: the hurt animation, knockback, and vanilla invulnerability
            // ticks all still apply on a zero-damage event.
            event.damage = 0.0
        }
    }
}
