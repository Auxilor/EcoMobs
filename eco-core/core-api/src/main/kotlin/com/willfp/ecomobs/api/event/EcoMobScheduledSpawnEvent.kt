package com.willfp.ecomobs.api.event

import com.willfp.ecomobs.api.mob.LivingMob
import com.willfp.ecomobs.api.schedule.ScheduledPoint
import org.bukkit.event.Event
import org.bukkit.event.HandlerList

/** Called when a mob spawns at one of its scheduled points, before the broadcast is sent. */
class EcoMobScheduledSpawnEvent(
    override val mob: LivingMob,
    val point: ScheduledPoint
) : Event(), MobEvent {
    override fun getHandlers(): HandlerList = HANDLERS

    companion object {
        private val HANDLERS = HandlerList()

        @JvmStatic
        fun getHandlerList(): HandlerList = HANDLERS
    }
}
