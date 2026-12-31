package wiki.ecohub.ecomobs.mobs.integration

import wiki.ecohub.ecomobs.mobs.service.MobService
import wiki.ecohub.ecomobs.mobs.service.TopDamagerService
import org.bukkit.entity.Mob
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.entity.EntityDeathEvent
import wiki.ecohub.game.entity.player.PlayerUtils

/** Credits players with the damage they do to mobs. */
class TopDamagerListener(
    private val mobs: MobService,
    private val topDamagers: TopDamagerService
) : Listener {
    /**
     * Only our own mobs are credited: nothing reads the damage of anything else, and
     * crediting every mob on the server would grow the map without bound.
     *
     * Staged mobs zero their damage before this runs, so DamageStageHandler credits them.
     */
    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    fun handle(event: EntityDamageByEntityEvent) {
        val player = PlayerUtils.tryAsPlayer(event.damager) ?: return
        val victim = event.entity as? Mob
        val ecoMob = victim?.let { mobs.getMob(it) }

        if (victim != null && ecoMob != null && !ecoMob.usesDamageStages) {
            topDamagers.credit(victim, player, event.damage)
        }
    }

    /**
     * Drops the damage recorded against a mob that died, once every other handler of
     * the death has run, so kill triggers in other plugins can still read it.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    fun handle(event: EntityDeathEvent) {
        topDamagers.forget(event.entity.uniqueId)
    }
}
