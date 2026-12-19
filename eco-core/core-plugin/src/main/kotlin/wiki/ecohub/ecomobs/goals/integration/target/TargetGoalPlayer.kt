package wiki.ecohub.ecomobs.goals.integration.target

import java.util.EnumSet
import org.bukkit.GameMode
import org.bukkit.entity.Mob
import org.bukkit.entity.Player
import wiki.ecohub.game.entity.ai.CustomGoal
import wiki.ecohub.game.entity.ai.GoalFlag
import wiki.ecohub.game.entity.getAttributeValue

/** How far a player-targeting goal looks when its config sets no range. */
internal const val DEFAULT_TARGET_RANGE = 40.0

/** How often, in ticks, a player-targeting goal looks when its config sets no interval. */
internal const val DEFAULT_TARGET_INTERVAL = 10

/**
 * Periodically targets a player in range, chosen by [select].
 *
 * Ported from the EcoBosses target modes. Unlike vanilla target goals, the target is
 * kept when no player can be chosen.
 *
 * In `selectTarget`: The goal selector doesn't run every tick, so this counts lived ticks instead.
 */
abstract class TargetGoalPlayer(
    private val range: Double,
    private val interval: Int
) : CustomGoal<Mob>() {
    protected lateinit var mob: Mob
    private var nextSelectTick = 0

    /**
     * Choose a player to target from a non-empty list, or null to choose none.
     */
    protected abstract fun select(players: List<Player>): Player?

    protected val Player.armor: Double
        get() = getAttributeValue("minecraft:armor") ?: 0.0

    override fun initialize(mob: Mob) {
        this.mob = mob
    }

    override fun canUse(): Boolean = selectTarget()

    override fun canContinueToUse(): Boolean = mob.ticksLived < nextSelectTick || selectTarget()

    private fun selectTarget(): Boolean {
        if (mob.ticksLived < nextSelectTick) {
            return false
        }

        nextSelectTick = mob.ticksLived + interval

        val players = mob.getNearbyEntities(range, range, range)
            .asSequence()
            .filterIsInstance<Player>()
            .filter { it.gameMode == GameMode.SURVIVAL || it.gameMode == GameMode.ADVENTURE }
            .toList()
        val target = players.takeIf { it.isNotEmpty() }?.let { select(it) }

        if (target != null && mob.target != target) {
            mob.target = target
        }

        return target != null
    }

    override fun getFlags(): EnumSet<GoalFlag> = EnumSet.of(GoalFlag.TARGET)
}
