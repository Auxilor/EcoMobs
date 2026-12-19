package wiki.ecohub.ecomobs.api.mob

import wiki.ecohub.ecomobs.api.stage.DamageStage
import java.util.UUID
import org.bukkit.entity.Mob
import org.bukkit.entity.Player

/** A spawned mob, alive in the world. */
interface LivingMob {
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

    /** The current damage stage, or null if the mob does not use stages. */
    val damageStage: DamageStage?

    /** The 1-based position of the current damage stage. Zero if the mob does not use stages. */
    val damageStageNumber: Int

    /** Progress through the current damage stage, from 0 to 1. */
    val damageStageProgress: Double

    /** What is left of the current stage, in whatever its mode counts. Zero without stages. */
    val stageRemaining: Double

    /** The players who have damaged the mob, most damage first. */
    val topDamagers: List<TopDamager>

    /** The last player to damage the mob, or null if no player has. */
    val lastDamager: UUID?

    /** Kill the mob, giving its drops to [player], or dropping them with no player. */
    fun kill(player: Player?, removeTracking: Boolean = true)

    /** Despawn the mob, firing the despawn event. */
    fun despawn()
}
