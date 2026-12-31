package wiki.ecohub.ecomobs.api.mob

import org.bukkit.inventory.ItemStack
import wiki.ecohub.ecomobs.api.category.MobCategory
import wiki.ecohub.ecomobs.api.schedule.ScheduledPoint

/** What a mob config says a mob is. */
interface MobDefinition {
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

    /** The raw, unformatted display name. */
    val rawDisplayName: String

    /** The blocks that spawn the mob when built, or null if it has no totem. */
    val totem: SpawnTotem?

    /** A copy of the mob's spawn egg item, or null if it has no spawn egg. */
    val spawnEggItem: ItemStack?

    /** The points the mob spawns at on a schedule. Empty if it does not spawn on a schedule. */
    val scheduledPoints: List<ScheduledPoint>
}
