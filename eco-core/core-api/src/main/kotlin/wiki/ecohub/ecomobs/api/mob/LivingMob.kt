package wiki.ecohub.ecomobs.api.mob

import org.bukkit.entity.Mob
import org.bukkit.entity.Player
import java.util.UUID

/** A spawned mob, alive in the world. */
interface LivingMob : StageProgress {
    /**
     * The configured mob this is a spawn of.
     */
    val mob: EcoMob

    /**
     * The entity in the world.
     */
    val entity: Mob

    /**
     * Whether the entity is still alive and valid.
     */
    val isAlive: Boolean

    /**
     * The formatted display name, with placeholders filled in.
     */
    val displayName: String

    /** Ticks left until removed due to lifespan. */
    val ticksLeft: Int

    /** The players who have damaged the mob, most damage first. */
    val topDamagers: List<TopDamager>

    /** The last player to damage the mob, or null if no player has. */
    val lastDamager: UUID?

    /** Kill the mob, giving its drops to [player], or dropping them with no player. */
    fun kill(player: Player?, removeTracking: Boolean = true)

    /** Despawn the mob, firing the despawn event. */
    fun despawn()
}
