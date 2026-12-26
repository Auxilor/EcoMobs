package wiki.ecohub.ecomobs.api.event

import wiki.ecohub.ecomobs.api.mob.LivingMob
import wiki.ecohub.ecomobs.api.schedule.ScheduledPoint
import org.bukkit.event.Event
import org.bukkit.event.HandlerList

/** Called when a mob spawns at one of its scheduled points, before the broadcast is sent. */
class EcoMobScheduledSpawnEvent(
    override val mob: LivingMob,
    /**
     * The scheduled point the mob spawned at.
     */
    val point: ScheduledPoint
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
