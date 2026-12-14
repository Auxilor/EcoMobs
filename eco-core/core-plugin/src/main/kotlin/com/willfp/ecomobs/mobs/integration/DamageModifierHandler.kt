package com.willfp.ecomobs.mobs.integration

import com.willfp.ecomobs.api.event.EcoMobDamageEvent
import com.willfp.ecomobs.core.combat.attributedPlayer
import com.willfp.ecomobs.core.event.EventDispatcher
import com.willfp.ecomobs.mobs.service.MobService
import org.bukkit.entity.Mob
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageEvent

/** Applies a mob's damage modifiers, then lets the API change the damage. */
class DamageModifierHandler(
    private val mobs: MobService,
    private val events: EventDispatcher
) : Listener {
    /**
     * Called here rather than from its own listener so it lands after the mob's own
     * modifiers and before DamageStageHandler, which runs at HIGH.
     */
    @EventHandler
    fun handle(event: EntityDamageEvent) {
        val bukkitMob = event.entity as? Mob ?: return
        val ecoMob = mobs.getMob(bukkitMob) ?: return

        val multiplier = ecoMob.getDamageModifier(event.cause)

        event.damage *= multiplier

        val living = ecoMob.getLivingMob(bukkitMob)

        if (living != null) {
            val damageEvent = EcoMobDamageEvent(living, event.attributedPlayer(), event.cause, event.damage)

            if (events.dispatch(damageEvent)) {
                event.damage = damageEvent.damage
            } else {
                event.isCancelled = true
            }
        }
    }
}
