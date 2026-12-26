package wiki.ecohub.ecomobs.mobs.integration.events

import wiki.ecohub.ecomobs.mobs.service.MobService
import org.bukkit.entity.Mob
import org.bukkit.event.EventHandler
import org.bukkit.event.entity.EntityDamageEvent
import wiki.ecohub.game.entity.toDispatcher
import wiki.ecohub.rules.trigger.TriggerData

class MobEventTakeDamage(
    private val mobs: MobService
) : MobEvent("take_damage") {
    @EventHandler
    fun handle(event: EntityDamageEvent) {
        val bukkitMob = event.entity as? Mob ?: return
        val living = mobs.getLivingMob(bukkitMob) ?: return

        val data = TriggerData(
            victim = bukkitMob,
            location = bukkitMob.location,
            event = event
        )

        living.handleEvent(this, data.dispatch(bukkitMob.toDispatcher()))
    }
}
