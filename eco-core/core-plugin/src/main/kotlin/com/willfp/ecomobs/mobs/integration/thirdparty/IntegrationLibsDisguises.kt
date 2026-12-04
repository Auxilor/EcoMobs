package com.willfp.ecomobs.mobs.integration.thirdparty

import com.willfp.ecomobs.mobs.service.MobService
import com.willfp.ecomobs.api.event.EcoMobSpawnEvent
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
        val mob = mobs.getMob(event.mob.mob.id) ?: return
        val entity = event.mob.entity

        val disguiseID = mob.getIntegrationConfig(integration).getStringOrNull("id") ?: return

        val disguise = DisguiseAPI.getCustomDisguise(disguiseID) ?: return

        DisguiseAPI.disguiseToAll(entity, disguise)
    }

    override fun getListeners(): Collection<Listener> = listOf(this)
}
