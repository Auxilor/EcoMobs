package com.willfp.ecomobs.api.event

import com.willfp.ecomobs.api.mob.LivingMob
import org.bukkit.event.Event
import org.bukkit.event.HandlerList

class EcoMobDespawnEvent(
    override val mob: LivingMob,
) : Event(), MobEvent {
    override fun getHandlers(): HandlerList {
        return HANDLERS
    }

    companion object {
        private val HANDLERS = HandlerList()

        @JvmStatic
        fun getHandlerList(): HandlerList {
            return HANDLERS
        }
    }
}
