package com.willfp.ecomobs.api.mob

import java.util.UUID

/** A player who has damaged a living mob, and how much damage they have dealt in total. */
data class TopDamager(
    val player: UUID,
    val damage: Double
)
