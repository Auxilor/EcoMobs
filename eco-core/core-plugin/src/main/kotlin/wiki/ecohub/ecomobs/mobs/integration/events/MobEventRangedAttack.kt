package wiki.ecohub.ecomobs.mobs.integration.events

import wiki.ecohub.ecomobs.mobs.service.MobService
import org.bukkit.entity.Mob
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.entity.EntityDamageByEntityEvent
import wiki.ecohub.game.entity.player.PlayerUtils
import wiki.ecohub.game.entity.toDispatcher
import wiki.ecohub.rules.trigger.TriggerData

class MobEventRangedAttack(
    private val mobs: MobService,
    private val anyAttack: MobEventAnyAttack
) : MobEvent("ranged_attack") {
    /**
     * If the damager is a player, it's a melee attack
     */
    @EventHandler
    fun handle(event: EntityDamageByEntityEvent) {
        val bukkitMob = event.entity as? Mob ?: return
        val living = mobs.getLivingMob(bukkitMob) ?: return

        val player = event.damager.takeIf { it !is Player }?.let { PlayerUtils.tryAsPlayer(it) }

        if (player != null) {
            val data = TriggerData(
                player = player,
                victim = bukkitMob,
                location = bukkitMob.location,
                event = event
            )

            living.handleEvent(this, data.dispatch(player.toDispatcher()))
            living.handleEvent(anyAttack, data.dispatch(player.toDispatcher()))
        }
    }
}
