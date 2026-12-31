package wiki.ecohub.ecomobs.mobs.integration.placeholders

import org.bukkit.GameMode
import wiki.ecohub.core.Eco
import wiki.ecohub.ecomobs.mobs.service.LivingMob

/**
 * Players in another Folia region are skipped, since reading their state from the mob's
 * region throws. Off Folia every player is owned, so nobody is skipped.
 *
 * Vanish plugins mark hidden players with "vanished" metadata. Those players are skipped
 * too, so the count never gives them away.
 */
object MobPlaceholderNearbyPlayers : MobPlaceholder("nearby_players") {
    override fun getValue(mob: LivingMob): String {
        val location = mob.entity.location
        val plugin = mob.mob.runtime.plugin
        val radius = plugin.configYml.getDouble("nearby-players-radius")

        return mob.entity.world.players.count { player ->
            Eco.get().isOwnedByCurrentRegion(player) &&
                player.gameMode != GameMode.SPECTATOR &&
                player.getMetadata("vanished").none { it.asBoolean() } &&
                player.location.distanceSquared(location) <= radius * radius
        }.toString()
    }
}
