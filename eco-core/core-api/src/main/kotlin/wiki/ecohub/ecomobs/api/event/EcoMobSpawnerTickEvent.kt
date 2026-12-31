package wiki.ecohub.ecomobs.api.event

import org.bukkit.Location
import org.bukkit.event.Cancellable
import org.bukkit.event.Event
import org.bukkit.event.HandlerList

/**
 * Called when a spawner is about to run a spawn cycle, after its nearby-mob cap has
 * been checked.
 *
 * EcoMobs ticks every spawner, so this is fired for vanilla spawners - dungeon spawners
 * and the rest - as well as its own.
 */
class EcoMobSpawnerTickEvent(
    override val location: Location,
    override val mobId: String?,
    /**
     * How many mobs the spawner spawns per cycle.
     */
    var spawnCount: Int,
    /**
     * How many spawners the stack holds, each of which spawns [spawnCount] mobs. One
     * when spawner stacking is off.
     */
    var stackSize: Int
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
