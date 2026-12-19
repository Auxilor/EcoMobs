package wiki.ecohub.ecomobs.api.mob

import java.util.UUID

/** A player who has damaged a living mob, and how much damage they have dealt in total. */
data class TopDamager(
    /**
     * The UUID of the player.
     */
    val player: UUID,
    /**
     * The total damage the player has dealt.
     */
    val damage: Double
)
