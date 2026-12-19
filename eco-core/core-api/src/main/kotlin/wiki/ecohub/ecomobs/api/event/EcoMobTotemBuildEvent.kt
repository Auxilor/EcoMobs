package wiki.ecohub.ecomobs.api.event

import wiki.ecohub.ecomobs.api.mob.EcoMob
import wiki.ecohub.ecomobs.api.mob.SpawnTotem
import org.bukkit.Location
import org.bukkit.entity.Player
import org.bukkit.event.Cancellable
import org.bukkit.event.HandlerList
import org.bukkit.event.player.PlayerEvent

/**
 * Called when a player completes a spawn totem and its conditions are met, before the
 * mob is spawned.
 */
class EcoMobTotemBuildEvent(
    /**
     * The mob the totem spawns.
     */
    val mob: EcoMob,
    /**
     * The totem that was built.
     */
    val totem: SpawnTotem,
    /**
     * Where the mob spawns.
     */
    val location: Location,
    player: Player
) : PlayerEvent(player), Cancellable {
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
