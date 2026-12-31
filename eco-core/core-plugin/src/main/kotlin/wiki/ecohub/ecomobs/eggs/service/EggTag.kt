package wiki.ecohub.ecomobs.eggs.service

import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import wiki.ecohub.core.platform.namespacedKeyOf
import wiki.ecohub.game.item.FastItemStack
import wiki.ecohub.game.item.fast

private val spawnEggKey = namespacedKeyOf(namespace = "ecomobs", key = "spawn_egg")

/** The ID of the mob this item is the spawn egg of, or null if it is not one. */
val ItemStack.ecoMobEggId: String?
    get() = this.fast().ecoMobEggId

/** The ID of the mob this item is the spawn egg of, or null if it is not one. */
var FastItemStack.ecoMobEggId: String?
    get() = this.persistentDataContainer.get(spawnEggKey, PersistentDataType.STRING)
    set(value) {
        if (value == null) {
            this.persistentDataContainer.remove(spawnEggKey)
        } else {
            this.persistentDataContainer.set(spawnEggKey, PersistentDataType.STRING, value)
        }
    }
