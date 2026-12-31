package wiki.ecohub.ecomobs.spawners.service

import org.bukkit.entity.Entity
import org.bukkit.persistence.PersistentDataType

/**
 * Where a mob came from, as far as the settings that treat spawner mobs differently go:
 * [fromSpawner] for any spawner, [fromNaturalSpawner] for one no player has placed, and
 * [fromPlacedSpawner] for one a player has.
 *
 * Mobs spawned before placed and natural spawners were told apart carry only
 * [fromSpawner], so they count as neither.
 */
data class SpawnerOrigin(
    val fromSpawner: Boolean,
    val fromNaturalSpawner: Boolean = false,
    val fromPlacedSpawner: Boolean = false
) {
    /**
     * Whether `spawners.spawn-one-hit` covers the mob: it came from a placed spawner.
     */
    val isOneHit: Boolean
        get() = fromPlacedSpawner

    /**
     * Whether a mob from here and a mob from [other] can share a stack. A stack carries
     * one set of markers, so mobs that sunlight burning or `spawners.spawn-one-hit`
     * would treat differently are kept apart, going by [rules]. With neither setting on,
     * any origins mix.
     */
    fun canShareStackWith(other: SpawnerOrigin, rules: SpawnerOriginRules): Boolean {
        val burnsAlike = !rules.sunlightSpawnerMobsOnly || fromSpawner == other.fromSpawner

        return burnsAlike && (!rules.spawnOneHit || isOneHit == other.isOneHit)
    }

    /**
     * Marks [entity] as coming from here, so the rest of the plugin can tell later.
     */
    fun markOn(entity: Entity) {
        val dataContainer = entity.persistentDataContainer

        if (fromSpawner) {
            dataContainer.set(entityFromSpawnerKey, PersistentDataType.BYTE, 1)
        }

        if (fromNaturalSpawner) {
            dataContainer.set(entityFromNaturalSpawnerKey, PersistentDataType.BYTE, 1)
        }

        if (fromPlacedSpawner) {
            dataContainer.set(entityFromPlacedSpawnerKey, PersistentDataType.BYTE, 1)
        }
    }

    companion object {
        /**
         * Where [entity] came from, read off the markers [markOn] left on it.
         */
        fun readFrom(entity: Entity): SpawnerOrigin {
            val dataContainer = entity.persistentDataContainer

            return SpawnerOrigin(
                fromSpawner = dataContainer.has(entityFromSpawnerKey, PersistentDataType.BYTE),
                fromNaturalSpawner = dataContainer.has(entityFromNaturalSpawnerKey, PersistentDataType.BYTE),
                fromPlacedSpawner = dataContainer.has(entityFromPlacedSpawnerKey, PersistentDataType.BYTE)
            )
        }
    }
}

/**
 * The settings that keep mobs from different spawners out of each other's stacks:
 * [sunlightSpawnerMobsOnly] when sunlight burning is on and only covers spawner mobs,
 * and [spawnOneHit] when `spawners.spawn-one-hit` is on.
 */
data class SpawnerOriginRules(
    val sunlightSpawnerMobsOnly: Boolean = false,
    val spawnOneHit: Boolean = false
) {
    companion object {
        /** No setting that keeps origins apart is on. */
        val NONE = SpawnerOriginRules()
    }
}
