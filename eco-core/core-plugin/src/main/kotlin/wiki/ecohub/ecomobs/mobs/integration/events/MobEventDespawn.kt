package wiki.ecohub.ecomobs.mobs.integration.events

import wiki.ecohub.ecomobs.mobs.service.LivingMob
import wiki.ecohub.ecomobs.api.event.EcoMobDespawnEvent
import org.bukkit.event.EventHandler
import wiki.ecohub.game.entity.toDispatcher
import wiki.ecohub.rules.trigger.TriggerData

class MobEventDespawn : MobEvent("despawn") {
    /** The event carries the plugin's own living mob, which is not tracked yet on spawn. */
    @EventHandler
    fun handle(event: EcoMobDespawnEvent) {
        val living = event.mob as? LivingMob ?: return

        val data = TriggerData(
            victim = living.entity,
            location = living.entity.location,
            event = event
        )

        living.handleEvent(this, data.dispatch(living.entity.toDispatcher()))
    }
}
