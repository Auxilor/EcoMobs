package wiki.ecohub.ecomobs.mobs.integration.thirdparty

import wiki.ecohub.ecomobs.mobs.service.MobService
import io.github.arcaneplugins.levelledmobs.events.MobPreLevelEvent
import org.bukkit.entity.Mob
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import wiki.ecohub.provider.ExternalProvider

/** Stops LevelledMobs levelling mobs that set `integrations.levelled-mobs.can-level: false`. */
class IntegrationLevelledMobs(
    private val mobs: MobService
) : Listener, ExternalProvider {
    private val integration = MobIntegration("levelled-mobs")

    @EventHandler
    fun handle(event: MobPreLevelEvent) {
        val bukkitEntity = event.entity as? Mob ?: return
        val ecoMob = mobs.getMob(bukkitEntity) ?: return

        if (!ecoMob.getIntegrationConfig(integration).getBool("can-level")) {
            event.isCancelled = true
        }
    }

    override fun getListeners(): Collection<Listener> = listOf(this)
}
