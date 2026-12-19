package wiki.ecohub.ecomobs.api.event

import org.bukkit.Location
import org.bukkit.entity.Player
import org.bukkit.event.Cancellable
import org.bukkit.event.Event
import org.bukkit.event.HandlerList

/**
 * Called when spawners are about to be added to a stack, whether by right-clicking it
 * or by placing against it.
 */
class EcoMobSpawnerStackEvent(
    override val location: Location,
    override val mobId: String?,
    /**
     * The player stacking the spawners, or null if something else did it.
     */
    val player: Player?,
    /**
     * The stack size before the merge.
     */
    val currentSize: Int,
    /**
     * How many spawners are added. Already capped to the room left in the stack;
     * lowering it takes fewer, and raising it is capped again afterwards.
     */
    var amount: Int
) : Event(), SpawnerEvent, Cancellable {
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
