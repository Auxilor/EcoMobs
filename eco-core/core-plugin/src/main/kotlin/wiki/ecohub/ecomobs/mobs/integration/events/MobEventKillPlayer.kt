package wiki.ecohub.ecomobs.mobs.integration.events

import wiki.ecohub.ecomobs.core.event.EventDispatcher
import wiki.ecohub.ecomobs.mobs.service.MobService
import wiki.ecohub.ecomobs.api.event.EcoMobKillPlayerEvent
import org.bukkit.entity.Mob
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import wiki.ecohub.core.event.EntityDeathByEntityEvent
import wiki.ecohub.game.entity.toDispatcher
import wiki.ecohub.rules.trigger.TriggerData

class MobEventKillPlayer(
    private val mobs: MobService,
    private val events: EventDispatcher
) : MobEvent("kill_player") {
    @EventHandler
    fun handle(event: EntityDeathByEntityEvent) {
        val player = event.victim as? Player ?: return
        val bukkitMob = event.killer as? Mob
        val living = bukkitMob?.let { mobs.getLivingMob(it) }

        if (bukkitMob != null && living != null) {
            val data = TriggerData(
                player = player,
                victim = bukkitMob,
                location = bukkitMob.location,
                event = event
            )

            events.dispatch(EcoMobKillPlayerEvent(living, player))

            living.handleEvent(this, data.dispatch(player.toDispatcher()))
        }
    }
}
