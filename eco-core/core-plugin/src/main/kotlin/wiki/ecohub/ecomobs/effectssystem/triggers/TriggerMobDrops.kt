package wiki.ecohub.ecomobs.effectssystem.triggers

import org.bukkit.event.EventHandler
import wiki.ecohub.ecomobs.api.event.EcoMobDropsEvent
import wiki.ecohub.game.entity.toDispatcher
import wiki.ecohub.game.world.toDispatcher
import wiki.ecohub.rules.holder.Dispatcher
import wiki.ecohub.rules.trigger.Trigger
import wiki.ecohub.rules.trigger.TriggerData
import wiki.ecohub.rules.trigger.TriggerParameter

object TriggerMobDrops : Trigger("ecomobs_mob_drops") {
    override val description = "Fires when an EcoMob's drop table has been rolled, before anything is given out."

    override val categories = setOf("ecomobs")

    override val additionalInfo = listOf(
        "Dispatched on the player the drops go to, and on the drop location otherwise.",
        "A stacked mob rolls its table once per mob, so this fires once per roll."
    )

    override val parameterDescriptions = mapOf(
        TriggerParameter.PLAYER to "The player the drops go to, if there is one.",
        TriggerParameter.LOCATION to "Where the drops land.",
        TriggerParameter.TEXT to "The ID of the mob that dropped them.",
        TriggerParameter.VALUE to "The experience dropped.",
        TriggerParameter.ALT_VALUE to "How many items were rolled."
    )

    override val parameters = setOf(
        TriggerParameter.PLAYER,
        TriggerParameter.LOCATION,
        TriggerParameter.TEXT,
        TriggerParameter.VALUE,
        TriggerParameter.ALT_VALUE,
        TriggerParameter.EVENT
    )

    /**
     * The drop location stands in when the drops fall on the ground.
     */
    @EventHandler(ignoreCancelled = true)
    fun handle(event: EcoMobDropsEvent) {
        val player = event.player

        val dispatcher: Dispatcher<*> = player?.toDispatcher() ?: event.location.toDispatcher()

        this.dispatch(
            dispatcher,
            TriggerData(
                player = player,
                location = event.location,
                text = event.ecoMob.id,
                value = event.experience.toDouble(),
                altValue = event.drops.size.toDouble(),
                event = event
            )
        )
    }
}
