package wiki.ecohub.ecomobs.api.event

import wiki.ecohub.ecomobs.api.mob.LivingMob
import org.bukkit.entity.Player
import org.bukkit.event.HandlerList
import org.bukkit.event.player.PlayerEvent

/**
 * Called when a player kills an EcoMob.
 *
 * @property mob The mob that was killed.
 * @param player The player who killed the mob.
 */
class EcoMobKillEvent(
    override val mob: LivingMob,
    player: Player,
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
