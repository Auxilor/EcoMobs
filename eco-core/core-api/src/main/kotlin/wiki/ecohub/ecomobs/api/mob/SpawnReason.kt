package wiki.ecohub.ecomobs.api.mob

/** Why a mob was spawned. */
enum class SpawnReason {
    /**
     * Spawned by a category's natural spawning.
     */
    NATURAL,
    /**
     * Spawned by building a spawn totem.
     */
    TOTEM,
    /**
     * Spawned from a spawn egg.
     */
    EGG,
    /**
     * Spawned by a command or another plugin.
     */
    COMMAND,
    /**
     * Spawned by a spawner.
     */
    SPAWNER,
    /**
     * Spawned at a scheduled point.
     */
    SCHEDULED
}
