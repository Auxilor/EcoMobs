package com.willfp.ecomobs.api.event

import com.willfp.ecomobs.api.mob.LivingMob
import com.willfp.ecomobs.api.mob.SpawnReason
import org.bukkit.event.Event
import org.bukkit.event.HandlerList

class EcoMobSpawnEvent(
    override val mob: LivingMob,
    val reason: SpawnReason,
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
