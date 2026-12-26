package wiki.ecohub.ecomobs.mobs.integration.thirdparty

import wiki.ecohub.ecomobs.mobs.service.MobService
import wiki.ecohub.ecomobs.api.event.EcoMobSpawnEvent
import me.libraryaddict.disguise.DisguiseAPI
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import wiki.ecohub.provider.ExternalProvider

/** Disguises mobs that set `integrations.libs-disguises.id`. */
class IntegrationLibsDisguises(
    private val mobs: MobService
) : Listener, ExternalProvider {
    private val integration = MobIntegration("libs-disguises")

    @EventHandler
    fun handle(event: EcoMobSpawnEvent) {
        val disguise = mobs.getMob(event.mob.mob.id)
            ?.run { getIntegrationConfig(integration).getStringOrNull("id") }
            ?.let { DisguiseAPI.getCustomDisguise(it) }

        if (disguise != null) {
            DisguiseAPI.disguiseToAll(event.mob.entity, disguise)
        }
    }

    override fun getListeners(): Collection<Listener> = listOf(this)
}
