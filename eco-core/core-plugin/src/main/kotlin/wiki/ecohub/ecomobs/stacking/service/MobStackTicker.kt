package wiki.ecohub.ecomobs.stacking.service

import wiki.ecohub.ecomobs.mobs.service.MobService
import org.bukkit.Bukkit
import org.bukkit.entity.Mob
import org.bukkit.entity.Player
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.core.scheduler.EcoTask
import wiki.ecohub.game.entity.runOwned
import wiki.ecohub.game.entity.setClientsideDisplayName
import wiki.ecohub.ui.text.formatEco
import wiki.ecohub.ui.text.toComponent

private const val NAMEPLATE_RATE = 5
private const val NAMEPLATE_RADIUS = 20.0
private const val SWEEP_RADIUS = 48.0

/**
 * Paints stack nameplates, and sweeps for mobs that drifted together after spawning.
 *
 * In `tick`: Refilled from the global region, spent from whichever region does the merging.
 *
 * In `tick`: The work touches entities, so it runs on the player's own region rather
 * than on the global one.
 *
 * In `renderNameplates`: An always-visible name renders through blocks, so it is only shown to a
 * player who can actually see the mob, and hidden again once they can't.
 *
 * In `sweepAround`: Stopping here rather than letting every mob ask and be turned down, as
 * the sweep runs over everything around the player.
 */
class MobStackTicker(
    private val plugin: EcoPlugin,
    private val settings: StackSettings,
    private val budget: MergeBudget,
    private val stacks: MobStacks,
    private val mobs: MobService
) {
    private var task: EcoTask? = null
    private var tick = 0

    fun start() {
        stop()

        if (!settings.enabled) {
            return
        }

        tick = 0
        task = plugin.scheduler.global().runTimer(1, 1) { tick() }
    }

    fun stop() {
        task?.cancel()
        task = null
    }

    private fun tick() {
        budget.refill()

        val nameplates = tick % NAMEPLATE_RATE == 0
        val sweep = tick % settings.sweepRate == 0

        tick++

        if (!nameplates && !sweep) {
            return
        }

        for (player in Bukkit.getOnlinePlayers()) {
            player.runOwned(plugin) {
                if (nameplates) {
                    renderNameplates(player)
                }

                if (sweep) {
                    sweepAround(player)
                }
            }
        }
    }

    private fun renderNameplates(player: Player) {
        for (mob in nearbyMobs(player, NAMEPLATE_RADIUS)) {
            if (!mob.stack.isStacked) {
                continue
            }

            val visible = player.hasLineOfSight(mob)

            mob.setClientsideDisplayName(player, nameplateFor(mob, player).toComponent(), visible)
        }
    }

    private fun sweepAround(player: Player) {
        for (mob in nearbyMobs(player, SWEEP_RADIUS)) {
            if (!budget.hasRemaining()) {
                return
            }

            stacks.tryMerge(mob)
        }
    }

    private fun nearbyMobs(player: Player, radius: Double): List<Mob> =
        player.getNearbyEntities(radius, radius, radius)
            .filterIsInstance<Mob>()

    // Rendered per player, so the nameplate can carry their placeholders too.
    private fun nameplateFor(mob: Mob, player: Player): String =
        settings.nameplate
            .replace(oldValue = "%size%", newValue = mob.stack.size.toString())
            .replace(oldValue = "%name%", newValue = displayNameOf(mob))
            .formatEco(player, true)

    private fun displayNameOf(mob: Mob): String {
        val living = mobs.getLivingMob(mob)

        return living?.displayName ?: mob.name
    }
}
