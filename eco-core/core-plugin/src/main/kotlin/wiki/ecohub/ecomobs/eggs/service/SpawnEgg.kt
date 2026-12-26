package wiki.ecohub.ecomobs.eggs.service

import org.bukkit.Location
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import wiki.ecohub.ecomobs.api.mob.SpawnReason
import wiki.ecohub.ecomobs.eggs.ui.BaseItem
import wiki.ecohub.ecomobs.mobs.service.EcoMob
import wiki.ecohub.ecomobs.mobs.service.LivingMob
import wiki.ecohub.game.entity.toDispatcher
import wiki.ecohub.rules.condition.ConditionList
import wiki.ecohub.rules.effect.emptyEffectList
import wiki.ecohub.rules.holder.BlankHolder
import wiki.ecohub.rules.holder.Holder
import wiki.ecohub.rules.holder.SimpleHolder
import wiki.ecohub.rules.trigger.TriggerData

private const val DISPENSER_PLAYER_RANGE = 5.0

/** A mob's spawn egg. */
class SpawnEgg(
    val conditions: ConditionList,
    val item: BaseItem,
    /** The crafting recipe, or null if the egg cannot be crafted. */
    val recipe: EggRecipe?
) {
    /** Holds the egg's conditions, so their not-met lines can be shown on it. */
    val holder: Holder = SimpleHolder(BlankHolder.id, emptyEffectList(), conditions)

    /** A new copy of the egg item. */
    val itemStack: ItemStack
        get() = item.item

    /**
     * Spawns [mob] if the egg's conditions are met.
     *
     * With no [player] (a dispenser), the conditions are checked against the nearest
     * player within [DISPENSER_PLAYER_RANGE] blocks; an egg with conditions and no
     * player nearby does not spawn.
     */
    fun trySpawn(mob: EcoMob, location: Location, player: Player?): LivingMob? {
        val conditionPlayer = player ?: location.nearestPlayer()

        val canSpawn = if (conditionPlayer == null) {
            conditions.isEmpty()
        } else {
            conditions.areMetAndTrigger(
                TriggerData(
                    player = conditionPlayer
                ).dispatch(conditionPlayer.toDispatcher())
            )
        }

        return if (canSpawn) mob.spawn(location, SpawnReason.EGG) else null
    }
}

/** How a spawn egg is crafted. */
class EggRecipe(
    val shape: List<String>,
    val permission: String?,
    val isShapeless: Boolean
)

private fun Location.nearestPlayer(): Player? {
    val world = this.world ?: return null

    return world.getNearbyEntities(
        this,
        DISPENSER_PLAYER_RANGE,
        DISPENSER_PLAYER_RANGE,
        DISPENSER_PLAYER_RANGE
    ) { it is Player }
        .minByOrNull { it.location.distanceSquared(this) } as? Player
}
