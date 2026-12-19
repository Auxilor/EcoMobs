package wiki.ecohub.ecomobs.spawners.service

/**
 * What a spawner puts out: [mobId], spawned inert when [noAI] is set, exactly as
 * vanilla's NoAI does. [natural] is for a spawner no player has placed, which is what
 * `stacking.natural-spawner-mobs` goes by.
 */
data class SpawnerMob(
    val mobId: String,
    val noAI: Boolean = false,
    val natural: Boolean = false
) {
    /**
     * Where the mobs this spawns come from.
     */
    val origin: SpawnerOrigin
        get() = SpawnerOrigin(fromSpawner = true, fromNaturalSpawner = natural, fromPlacedSpawner = !natural)
}
