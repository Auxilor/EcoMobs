package wiki.ecohub.ecomobs.api.mob

import wiki.ecohub.ecomobs.api.category.MobCategory
import wiki.ecohub.ecomobs.api.schedule.ScheduledPoint
import wiki.ecohub.ecomobs.api.stage.DamageStage
import java.util.UUID
import org.bukkit.Location
import org.bukkit.entity.Mob
import org.bukkit.entity.Player
import org.bukkit.event.entity.EntityDamageEvent.DamageCause
import org.bukkit.inventory.ItemStack

/** A configured mob. */
interface EcoMob {
    /**
     * The mob's ID.
     */
    val id: String

    /** The category of the mob. */
    val category: MobCategory

    /** If the mob can mount. */
    val canMount: Boolean

    /** The lifespan of the mob, in ticks. */
    val lifespan: Int

    /** The damage stages of the mob, in order. Empty if the mob does not use stages. */
    val damageStages: List<DamageStage>

    /** If the mob's fight is split into damage stages. */
    val usesDamageStages: Boolean
        get() = damageStages.isNotEmpty()

    /** The raw, unformatted display name. */
    val rawDisplayName: String

    /** The blocks that spawn the mob when built, or null if it has no totem. */
    val totem: SpawnTotem?

    /** A copy of the mob's spawn egg item, or null if it has no spawn egg. */
    val spawnEggItem: ItemStack?

    /** The points the mob spawns at on a schedule. Empty if it does not spawn on a schedule. */
    val scheduledPoints: List<ScheduledPoint>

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
