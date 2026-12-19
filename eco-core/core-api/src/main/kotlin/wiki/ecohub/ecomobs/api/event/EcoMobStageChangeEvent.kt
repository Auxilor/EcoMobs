package wiki.ecohub.ecomobs.api.event

import wiki.ecohub.ecomobs.api.mob.LivingMob
import wiki.ecohub.ecomobs.api.stage.DamageStage
import org.bukkit.entity.Player
import org.bukkit.event.Event
import org.bukkit.event.HandlerList

/**
 * Called when a mob finishes a damage stage, after that stage's end effects and before
 * the next one's start effects.
 */
class EcoMobStageChangeEvent(
    override val mob: LivingMob,
    /**
     * The stage that just finished.
     */
    val previousStage: DamageStage,
    /**
     * The stage now in progress, or null if that was the last one and the mob is about
     * to take its killing blow.
     */
    val stage: DamageStage?,
    /**
     * The 1-based position of [stage], or one past the last stage when it is null.
     */
    val stageNumber: Int,
    /**
     * The player whose hit ended the stage, or null if it came from elsewhere.
     */
    val player: Player?
) : Event(), MobEvent {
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
