package com.willfp.ecomobs.mob.placeholder.impl

import com.willfp.ecomobs.mob.LivingMob
import com.willfp.ecomobs.mob.placeholder.MobPlaceholder
import com.willfp.ecomobs.plugin
import org.bukkit.GameMode

object MobPlaceholderNearbyPlayers : MobPlaceholder("nearby_players") {
    override fun getValue(mob: LivingMob): String {
        val location = mob.entity.location
        val radius = plugin.configYml.getDouble("nearby-players-radius")

        return mob.entity.world.players.count {
            it.gameMode != GameMode.SPECTATOR && it.location.distanceSquared(location) <= radius * radius
        }.toString()
    }
}
