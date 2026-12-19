package wiki.ecohub.ecomobs.spawners.service

import wiki.ecohub.config.Config

/**
 * The settings a vanilla spawner ticks with: one the world generated, one from `/setblock`
 * or a world edit, or one EcoMobs has adopted.
 *
 * Read live rather than written into each spawner, so a config change and a reload
 * reaches every vanilla spawner, including ones adopted long ago. A spawner whose own
 * values were changed from vanilla's - a map maker's custom NBT - keeps them instead.
 */
class VanillaSpawnerDefaults {
    /**
     * What the server gives a spawner nobody has configured, used to tell a stock
     * spawner from a customised one.
     */
    object Stock {
        const val DELAY_MIN = 200
        const val DELAY_MAX = 800
        const val SPAWN_COUNT = 4
        const val SPAWN_RANGE = 4
        const val PLAYER_RANGE = 16
        const val MAX_NEARBY = 6
    }

    @Volatile
    var delayMin = Stock.DELAY_MIN
        private set
    @Volatile
    var delayMax = Stock.DELAY_MAX
        private set
    @Volatile
    var spawnCount = Stock.SPAWN_COUNT
        private set
    @Volatile
    var spawnRange = Stock.SPAWN_RANGE
        private set
    @Volatile
    var playerRange = Stock.PLAYER_RANGE
        private set
    @Volatile
    var maxNearby = Stock.MAX_NEARBY
        private set
    @Volatile
    var pickup = SpawnerDefaults.PICKUP
        private set

    /**
     * Whether the item a natural spawner gives back when mined has no-ai turned on, so
     * moving a dungeon spawner turns it into a farm spawner. The spawner keeps its AI for
     * as long as it stays where the world put it.
     */
    @Volatile
    var noAIWhenMined = true
        private set

    /**
     * Whether breaking a vanilla spawner a player has placed drops XP. A natural one
     * always drops it, on the one break it gets as a natural spawner, as in vanilla.
     */
    @Volatile
    var placedXp = false
        private set

    /** The current values, read together. */
    fun values(): SpawnerValues = SpawnerValues(
        delayMin = delayMin,
        delayMax = delayMax,
        spawnCount = spawnCount,
        spawnRange = spawnRange,
        playerRange = playerRange,
        maxNearby = maxNearby,
        pickup = pickup
    )

    fun reload(config: Config) {
        delayMin = config.getInt("spawners.vanilla-spawners.delay-min").coerceAtLeast(1)
        delayMax = config.getInt("spawners.vanilla-spawners.delay-max").coerceAtLeast(delayMin)
        spawnCount = config.getInt("spawners.vanilla-spawners.spawn-count").coerceAtLeast(0)
        spawnRange = config.getInt("spawners.vanilla-spawners.spawn-range").coerceAtLeast(0)
        playerRange = config.getInt("spawners.vanilla-spawners.player-range").coerceAtLeast(0)
        maxNearby = config.getInt("spawners.vanilla-spawners.max-nearby").coerceAtLeast(0)
        pickup = config.getString("spawners.vanilla-spawners.pickup")
            .lowercase()
            .takeIf { it in PICKUP_VALUES }
            ?: SpawnerDefaults.PICKUP
        noAIWhenMined = config.getBool("spawners.vanilla-spawners.no-ai-when-mined")
        placedXp = config.getBool("spawners.vanilla-spawners.placed-xp")
    }
}
