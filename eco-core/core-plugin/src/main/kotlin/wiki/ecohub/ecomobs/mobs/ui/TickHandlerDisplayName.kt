package wiki.ecohub.ecomobs.mobs.ui

import wiki.ecohub.ecomobs.mobs.service.LivingMob
import wiki.ecohub.ecomobs.mobs.service.TickHandler
import wiki.ecohub.ecomobs.stacking.service.stack
import kotlin.math.abs
import wiki.ecohub.game.entity.setClientsideDisplayName
import wiki.ecohub.ui.text.toComponent

private const val UPDATE_INTERVAL_TICKS = 5

/** Shows the mob's formatted display name to players close by. */
class TickHandlerDisplayName : TickHandler {
    /**
     * A stacked mob's nameplate comes from the stacking loop instead, so the two
     * don't fight over the same clientside name.
     */
    override fun tick(mob: LivingMob, tick: Int) {
        if (tick % UPDATE_INTERVAL_TICKS != 0 || mob.entity.stack.isStacked) {
            return
        }

        val location = mob.entity.location
        val players = mob.entity.trackedBy.filter { player ->
            val playerLocation = player.location
            abs(playerLocation.x - location.x) <= 20 &&
                abs(playerLocation.y - location.y) <= 20 &&
                abs(playerLocation.z - location.z) <= 20
        }

        if (players.isNotEmpty()) {
            val name = mob.displayName.toComponent()
            for (player in players) {
                mob.entity.setClientsideDisplayName(player, name, false)
            }
        }
    }
}
