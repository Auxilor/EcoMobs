package wiki.ecohub.ecomobs.api.mob

import org.bukkit.Location
import org.bukkit.entity.Mob
import org.bukkit.entity.Player
import org.bukkit.event.entity.EntityDamageEvent.DamageCause
import java.util.UUID

/** A configured mob. */
interface EcoMob : MobDefinition, StagedMob {
    /**
     * Every mob of this type currently tracked, in no particular order.
     *
     * A snapshot: mobs can be spawned and removed from other regions while it is read.
     */
    val livingMobs: Collection<LivingMob>

    /** The living mob for [mob], or null if [mob] is not this mob. */
    fun getLivingMob(mob: Mob): LivingMob?

    /** The tracked living mob with [uuid], or null if there is none. */
    fun getLivingMob(uuid: UUID): LivingMob?

    /** Spawn the mob at [location], firing the pre-spawn and spawn events. */
    fun spawn(location: Location, reason: SpawnReason): LivingMob?

    /** The multiplier on damage of [cause] that the mob takes. */
    fun getDamageModifier(cause: DamageCause): Double

    /** Roll the drops and give them to [player], or drop them at [location] with no player. */
    fun spawnDrops(location: Location, player: Player?)
}
