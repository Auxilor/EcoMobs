package wiki.ecohub.ecomobs.api.event

import org.bukkit.entity.Mob
import org.bukkit.event.Event
import org.bukkit.event.HandlerList

/**
 * Called when a stacked mob dies, before the stack is either paid out in full or split.
 */
class EcoMobStackDeathEvent(
    override val entity: Mob,
    /**
     * The size of the stack that died.
     */
    val size: Int,
    /**
     * Whether the whole stack dies at once, paying out every mob's rewards. When false,
     * only the one mob dies and the rest come back. Starts as the configured setting.
     */
    var killWholeStack: Boolean
) : Event(), MobStackEvent {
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
