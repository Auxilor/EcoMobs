package wiki.ecohub.ecomobs.api.event

import wiki.ecohub.ecomobs.api.mob.EcoMob
import org.bukkit.Location
import org.bukkit.entity.Player
import org.bukkit.event.Cancellable
import org.bukkit.event.Event
import org.bukkit.event.HandlerList
import org.bukkit.inventory.ItemStack

/**
 * Called once the mob's drop table has been rolled, before anything is given out.
 * Cancelling drops nothing at all.
 *
 * Fired once per mob of a stack, as each one rolls the table separately.
 */
class EcoMobDropsEvent(
    /**
     * The mob whose drops were rolled.
     */
    val ecoMob: EcoMob,
    /**
     * Where the drops are given out.
     */
    val location: Location,
    /**
     * The player the drops go to, or null if they fall on the ground.
     */
    val player: Player?,
    /**
     * The items rolled, which can be edited in place.
     */
    val drops: MutableList<ItemStack>,
    /**
     * The experience dropped, which can be changed.
     */
    var experience: Int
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
