package wiki.ecohub.ecomobs.mobs.integration.events

import wiki.ecohub.ecomobs.core.event.EventDispatcher
import wiki.ecohub.ecomobs.mobs.service.MobService
import wiki.ecohub.ecomobs.api.event.EcoMobKillEvent
import org.bukkit.entity.Mob
import org.bukkit.event.EventHandler
import wiki.ecohub.core.event.EntityDeathByEntityEvent
import wiki.ecohub.game.entity.player.PlayerUtils
import wiki.ecohub.game.entity.toDispatcher
import wiki.ecohub.rules.trigger.TriggerData

class MobEventKill(
    private val mobs: MobService,
    private val events: EventDispatcher
) : MobEvent("kill") {
    /**
     * Tracking isn't removed here because it's removed in MobEventDeath, which is called after this one.
     * Otherwise, player kills wouldn't fire the death event.
     */
    @EventHandler
    fun handle(event: EntityDeathByEntityEvent) {
        val player = PlayerUtils.tryAsPlayer(event.killer) ?: return
        val bukkitMob = event.victim as? Mob
        val living = bukkitMob?.let { mobs.getLivingMob(it) }

        if (bukkitMob != null && living != null) {
            val data = TriggerData(
                player = player,
                victim = bukkitMob,
                location = bukkitMob.location,
                event = event
            )

            event.deathEvent.drops.clear()

            events.dispatch(EcoMobKillEvent(living, player))

            living.handleEvent(this, data.dispatch(player.toDispatcher()))

            living.kill(
                player,
                removeTracking = false
            )
        }
    }
}
