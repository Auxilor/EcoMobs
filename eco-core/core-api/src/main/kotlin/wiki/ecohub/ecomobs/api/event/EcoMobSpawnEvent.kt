package wiki.ecohub.ecomobs.api.event

import wiki.ecohub.ecomobs.api.mob.LivingMob
import wiki.ecohub.ecomobs.api.mob.SpawnReason
import org.bukkit.event.Event
import org.bukkit.event.HandlerList

/**
 * Called after an EcoMob has spawned.
 */
class EcoMobSpawnEvent(
    override val mob: LivingMob,
    /**
     * Why the mob spawned.
     */
    val reason: SpawnReason,
) : Event(), MobEvent {
    override fun getHandlers(): HandlerList = HANDLERS

    /**
     * Holds the handler list shared by every instance of this event.
     */
    companion object {
        private val HANDLERS = HandlerList()

        /**
         * Gets the handler list for this event.
         *
         * @return The handler list.
         */
        @JvmStatic
        fun getHandlerList(): HandlerList = HANDLERS
    }
}
