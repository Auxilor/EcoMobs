package wiki.ecohub.ecomobs.api.event

import wiki.ecohub.ecomobs.api.mob.LivingMob
import org.bukkit.entity.Player
import org.bukkit.event.HandlerList
import org.bukkit.event.player.PlayerEvent

/**
 * Called when an EcoMob kills a player.
 */
class EcoMobKillPlayerEvent(
    override val mob: LivingMob,
    player: Player
) : PlayerEvent(player), MobEvent {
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
