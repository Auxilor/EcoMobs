package wiki.ecohub.ecomobs.core.combat

import org.bukkit.entity.Player
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.entity.EntityDamageEvent
import wiki.ecohub.game.entity.player.PlayerUtils

/** The player behind the damage, through projectiles and tamed animals, or null if there is none. */
fun EntityDamageEvent.attributedPlayer(): Player? =
    PlayerUtils.tryAsPlayer((this as? EntityDamageByEntityEvent)?.damager)
