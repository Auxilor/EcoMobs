package wiki.ecohub.ecomobs.api.event

import org.bukkit.Location
import org.bukkit.event.Event
import org.bukkit.event.HandlerList

/**
 * Called for every custom spawner caught in an explosion, whether or not it is
 * explosion proof. Set [isProtected] to decide whether it survives.
 */
class EcoMobSpawnerExplodeEvent(
    override val location: Location,
    override val mobId: String?,
    /**
     * How many spawners are stacked in the block.
     */
    val stackSize: Int,
    /**
     * Whether the spawner survives the explosion. Starts as the spawner's own
     * explosion-proof setting.
     */
    var isProtected: Boolean
) : Event(), SpawnerEvent {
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
