package wiki.ecohub.ecomobs.categories.service.spawning

import wiki.ecohub.ecomobs.categories.model.SpawnPointType
import wiki.ecohub.ecomobs.mobs.service.EcoMob
import wiki.ecohub.ecomobs.mobs.service.LivingMob
import wiki.ecohub.ecomobs.api.mob.SpawnReason
import org.bukkit.Location

class SpawnPoint(
    val location: Location,
    val type: SpawnPointType
) {
    private var hasBeenUsed = false

    /**
     * Spawn a mob at this spawnpoint.
     */
    fun spawn(mob: EcoMob, reason: SpawnReason): LivingMob? {
        if (hasBeenUsed) {
            return null
        }

        hasBeenUsed = true

        return mob.spawn(location, reason)
    }

    override fun hashCode(): Int {
        var result = location.hashCode()
        result = 31 * result + type.hashCode()
        return result
    }

    override fun equals(other: Any?): Boolean {
        return other is SpawnPoint &&
                this.location == other.location &&
                this.type == other.type
    }
}
