package com.willfp.ecomobs.mobs.service

import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import org.bukkit.Bukkit
import org.bukkit.entity.Mob
import org.bukkit.entity.Player
import wiki.ecohub.core.stdlib.NamedValue
import wiki.ecohub.core.stdlib.toNiceString
import wiki.ecohub.game.entity.player.PlayerUtils

data class Damager(
    val uuid: UUID, var damage: Double
)

/** The damage each player has done to each mob, for top damager rankings. */
class TopDamagerService(
    private val places: () -> Int
) {
    /**
     * Damage per mob, keyed by the mob's UUID.
     *
     * Held here rather than in Bukkit metadata, whose backing store is one server-wide
     * HashMap that every region thread would be writing to at once. Entries are dropped
     * in [forget] when the mob is removed.
     */
    private val damagers = ConcurrentHashMap<UUID, List<Damager>>()

    /**
     * The last player to damage each mob, keyed by the mob's UUID.
     */
    private val lastDamagers = ConcurrentHashMap<UUID, UUID>()

    fun credit(victim: Mob, player: Player, amount: Double) {
        if (amount <= 0.0) {
            return
        }

        val uuid = player.uniqueId

        // A single atomic rebuild, so two players damaging the same mob from either side
        // of a region border can't lose each other's contribution.
        damagers.compute(victim.uniqueId) { _, existing ->
            val updated = (existing ?: emptyList())
                .filter { it.uuid != uuid }
                .toMutableList()

            val previous = existing?.firstOrNull { it.uuid == uuid }?.damage ?: 0.0

            updated.add(Damager(uuid, previous + amount))
            updated.sortedByDescending { it.damage }
        }

        lastDamagers[victim.uniqueId] = uuid
    }

    /**
     * The players who have damaged a mob, most damage first.
     */
    fun getDamagers(mob: Mob): List<Damager> {
        return damagers[mob.uniqueId] ?: emptyList()
    }

    fun getLastDamager(mob: Mob): UUID? {
        return lastDamagers[mob.uniqueId]
    }

    /**
     * Drops the damage recorded against a mob, once it is gone.
     */
    fun forget(uuid: UUID) {
        damagers.remove(uuid)
        lastDamagers.remove(uuid)
    }

    fun generatePlaceholders(mob: Mob): List<NamedValue> {
        val topDamagers = damagers[mob.uniqueId] ?: emptyList()

        return (0 until places()).flatMap { index ->
            val damager = topDamagers.getOrNull(index)
            val offlinePlayer = damager?.let { Bukkit.getOfflinePlayer(it.uuid) }

            listOf(
                NamedValue(
                    "top_damager_${index + 1}_name",
                    if (damager == null) "" else offlinePlayer?.name ?: "Unknown"
                ),
                NamedValue(
                    "top_damager_${index + 1}_display",
                    if (damager == null) "" else offlinePlayer?.let { PlayerUtils.getSavedDisplayName(it) } ?: "Unknown"
                ),
                NamedValue(
                    "top_damager_${index + 1}_damage",
                    damager?.damage?.toNiceString() ?: "0"
                )
            )
        }
    }
}
