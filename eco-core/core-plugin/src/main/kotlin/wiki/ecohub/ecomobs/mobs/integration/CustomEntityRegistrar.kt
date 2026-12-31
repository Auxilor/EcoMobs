package wiki.ecohub.ecomobs.mobs.integration

import wiki.ecohub.ecomobs.api.mob.SpawnReason
import wiki.ecohub.ecomobs.mobs.service.EcoMob
import wiki.ecohub.ecomobs.mobs.service.ecoMobId
import org.bukkit.entity.Mob
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.game.entity.CustomEntity
import wiki.ecohub.game.lookup.LookupKey

/** Registers each mob as a custom entity, so other plugins can look it up and spawn it. */
class CustomEntityRegistrar(
    private val plugin: EcoPlugin
) {
    fun register(mobs: Collection<EcoMob>) {
        for (mob in mobs) {
            @LookupKey("ecomobs:<id>")
            CustomEntity(
                plugin.createNamespacedKey(mob.id),
                { (it as? Mob)?.ecoMobId == mob.id }
            ) {
                mob.spawn(it, SpawnReason.COMMAND)?.entity ?: error("Could not spawn mob ${mob.id}")
            }.register()
        }
    }
}
