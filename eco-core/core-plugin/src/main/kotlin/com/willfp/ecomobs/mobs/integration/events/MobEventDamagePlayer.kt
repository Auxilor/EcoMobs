package com.willfp.ecomobs.mobs.integration.events

import com.willfp.ecomobs.mobs.service.MobService
import org.bukkit.entity.Mob
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.entity.EntityDamageByEntityEvent
import wiki.ecohub.game.entity.toDispatcher
import wiki.ecohub.rules.trigger.TriggerData

class MobEventDamagePlayer(
    private val mobs: MobService
) : MobEvent("damage_player") {
    @EventHandler
    fun handle(event: EntityDamageByEntityEvent) {
        val player = event.entity as? Player ?: return
        val bukkitMob = event.damager as? Mob ?: return
        val living = mobs.getLivingMob(bukkitMob) ?: return

        val data = TriggerData(
            player = player,
            victim = bukkitMob,
            location = bukkitMob.location,
            event = event
        )

        living.handleEvent(this, data.dispatch(player.toDispatcher()))
    }
}
