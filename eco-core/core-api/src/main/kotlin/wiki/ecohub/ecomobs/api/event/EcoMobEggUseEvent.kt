package wiki.ecohub.ecomobs.api.event

import wiki.ecohub.ecomobs.api.mob.EcoMob
import org.bukkit.Location
import org.bukkit.entity.Player
import org.bukkit.event.Cancellable
import org.bukkit.event.Event
import org.bukkit.event.HandlerList

/**
 * Called when a spawn egg is about to spawn its mob, before the egg's conditions are
 * tested. Cancelling stops the spawn and leaves the egg in the inventory.
 */
class EcoMobEggUseEvent(
    /**
     * The mob the egg spawns.
     */
    val mob: EcoMob,
    /**
     * Where the mob spawns.
     */
    val location: Location,
    /**
     * The player using the egg, or null if a dispenser fired it.
     */
    val player: Player?,
    /**
     * What used the egg.
     */
    val source: Source
) : Event(), Cancellable {
    private var isCancelled: Boolean = false

    /**
     * What used the egg.
     */
    enum class Source {
        /**
         * A player right-clicked a block with the egg.
         */
        PLAYER,

        /**
         * A dispenser or dropper fired the egg.
         */
        DISPENSER
    }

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
