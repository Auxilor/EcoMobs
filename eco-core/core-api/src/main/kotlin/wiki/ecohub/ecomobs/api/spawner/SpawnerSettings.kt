package wiki.ecohub.ecomobs.api.spawner

/** What a spawner block or spawner item is set to, with unset values filled in from the defaults. */
data class SpawnerSettings(
    /**
     * The ID of the mob the spawner spawns, or null if none is set.
     */
    val mob: String?,
    /**
     * The shortest delay between spawn cycles, in ticks.
     */
    val delayMin: Int,
    /**
     * The longest delay between spawn cycles, in ticks.
     */
    val delayMax: Int,
    /**
     * How many mobs spawn per cycle.
     */
    val spawnCount: Int,
    /**
     * How far from the spawner mobs can appear, in blocks.
     */
    val spawnRange: Int,
    /**
     * How close a player must be for the spawner to run, in blocks.
     */
    val playerRange: Int,
    /**
     * The most mobs that can be near the spawner before it stops spawning.
     */
    val maxNearby: Int,
    /**
     * The pickup rule, which decides whether breaking the spawner drops it.
     */
    val pickup: String,
    /**
     * The particle shown while the spawner works, or null for none.
     */
    val particle: String?,
    /**
     * Whether the spawner survives explosions.
     */
    val explosionProof: Boolean,
    /**
     * Whether mobs from the spawner spawn without AI.
     */
    val noAI: Boolean,
    /**
     * How many spawners are stacked in the block.
     */
    val stackSize: Int
)
