package com.willfp.ecomobs.mobs.service

/**
 * Handle ticking mobs.
 */
interface TickHandler {
    /**
     * Tick the mob.
     */
    fun tick(mob: LivingMob, tick: Int)

    /**
     * Called when the mob is removed, or when its chunk unloads.
     */
    fun onRemove(mob: LivingMob, tick: Int) {
        // Override when needed
    }
}
