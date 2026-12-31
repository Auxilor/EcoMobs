package wiki.ecohub.ecomobs.mobs.integration.events

import org.bukkit.entity.Entity
import org.bukkit.entity.Mob
import org.bukkit.entity.Player
import org.bukkit.entity.Projectile
import org.bukkit.event.EventHandler
import org.bukkit.event.entity.EntityDamageByEntityEvent
import wiki.ecohub.ecomobs.mobs.service.MobService
import wiki.ecohub.game.entity.toDispatcher
import wiki.ecohub.rules.trigger.TriggerData

class MobEventMeleeAttack(
    private val mobs: MobService,
    private val anyAttack: MobEventAnyAttack
) : MobEvent("melee_attack") {
    /**
     * [MobEventRangedAttack] handles the projectiles of players. Other projectiles are an attack,
     * but not a melee one.
     */
    @EventHandler
    fun handle(event: EntityDamageByEntityEvent) {
        val bukkitMob = event.entity as? Mob ?: return
        val living = mobs.getLivingMob(bukkitMob)?.takeUnless { event.damager.isShotByPlayer() } ?: return
        val damager = event.damager
        val data = TriggerData(
            player = damager as? Player,
            victim = bukkitMob,
            location = bukkitMob.location,
            event = event
        )

        if (damager !is Projectile) {
            living.handleEvent(this, data.dispatch(damager.toDispatcher()))
        }

        living.handleEvent(anyAttack, data.dispatch(damager.toDispatcher()))
    }
}

private fun Entity.isShotByPlayer(): Boolean = this is Projectile && shooter is Player
