package wiki.ecohub.ecomobs.api.event

import wiki.ecohub.ecomobs.api.mob.LivingMob
import org.bukkit.event.Event
import org.bukkit.event.HandlerList

/**
 * Called when an EcoMob despawns.
 */
class EcoMobDespawnEvent(
    override val mob: LivingMob,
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
