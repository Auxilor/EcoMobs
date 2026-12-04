package com.willfp.ecomobs.mobs.integration.events

import com.willfp.ecomobs.core.event.EventDispatcher
import com.willfp.ecomobs.mobs.service.MobService
import com.willfp.ecomobs.api.event.EcoMobDeathEvent
import org.bukkit.entity.Mob
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.entity.EntityDeathEvent
import wiki.ecohub.game.entity.toDispatcher
import wiki.ecohub.rules.trigger.TriggerData

class MobEventDeath(
    private val mobs: MobService,
    private val events: EventDispatcher
) : MobEvent("death") {
    // Highest priority to let player run first
    @EventHandler(priority = EventPriority.HIGHEST)
    fun handle(event: EntityDeathEvent) {
        val bukkitMob = event.entity as? Mob ?: return
        val living = mobs.getLivingMob(bukkitMob) ?: return

        val data = TriggerData(
            victim = bukkitMob,
            location = bukkitMob.location,
            event = event
        )

        // Clear default drops
        event.drops.clear()

        events.dispatch(EcoMobDeathEvent(living))

        living.handleEvent(this, data.dispatch(bukkitMob.toDispatcher()))
        living.kill(null)
    }
}
