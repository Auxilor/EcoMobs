package wiki.ecohub.ecomobs.api.event

import wiki.ecohub.ecomobs.api.mob.EcoMob
import wiki.ecohub.ecomobs.api.mob.SpawnReason
import org.bukkit.event.Cancellable
import org.bukkit.event.Event
import org.bukkit.event.HandlerList

/**
 * Called before an EcoMob is spawned. Cancelling stops the spawn.
 */
class EcoMobPreSpawnEvent(
    /**
     * The mob about to spawn.
     */
    val mob: EcoMob,
    /**
     * Why the mob is spawning.
     */
    val reason: SpawnReason,
) : Event(), Cancellable {
    private var isCancelled: Boolean = false

    override fun isCancelled(): Boolean = isCancelled

    override fun setCancelled(cancelled: Boolean) {
        isCancelled = cancelled
    }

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
