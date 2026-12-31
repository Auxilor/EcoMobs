package wiki.ecohub.ecomobs.mobs.integration.events

import wiki.ecohub.ecomobs.mobs.service.MobService
import org.bukkit.entity.Mob
import org.bukkit.event.EventHandler
import org.bukkit.event.player.PlayerInteractEntityEvent
import wiki.ecohub.game.entity.toDispatcher
import wiki.ecohub.rules.trigger.TriggerData

class MobEventInteract(
    private val mobs: MobService
) : MobEvent("interact") {
    @EventHandler
    fun handle(event: PlayerInteractEntityEvent) {
        val bukkitMob = event.rightClicked as? Mob ?: return
        val living = mobs.getLivingMob(bukkitMob) ?: return
        val player = event.player

        val data = TriggerData(
            player = player,
            victim = bukkitMob,
            location = bukkitMob.location,
            event = event
        )

        living.handleEvent(this, data.dispatch(player.toDispatcher()))
    }
}
