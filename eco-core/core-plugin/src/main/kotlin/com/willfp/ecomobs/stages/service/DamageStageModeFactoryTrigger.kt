package com.willfp.ecomobs.stages.service

import com.willfp.ecomobs.mobs.service.ecoMobId
import com.willfp.ecomobs.core.error.LoadContext
import com.willfp.ecomobs.mobs.service.EcoMob
import org.bukkit.entity.Mob
import org.bukkit.entity.Player
import org.bukkit.event.entity.EntityDamageEvent
import wiki.ecohub.config.Config
import wiki.ecohub.game.entity.runOwned
import wiki.ecohub.rules.counter.Accumulator
import wiki.ecohub.rules.counter.Counter
import wiki.ecohub.rules.counter.Counters

/**
 * A pool of counts fed by libreforge counters rather than by damage. Anything that can
 * be counted can end the stage: ores mined, mobs killed, levels gained.
 */
object DamageStageModeFactoryTrigger : DamageStageModeFactory("trigger") {
    /**
     * How far the stage reaches from the player who earned a count, in blocks, when the
     * stage doesn't set a radius of its own.
     */
    private const val DEFAULT_RADIUS = 32.0

    override val placeholderName = "count"

    override fun create(
        config: Config,
        key: Int,
        context: LoadContext
    ): DamageStageMode? {
        val amount = config.getDouble("required-count")

        if (amount <= 0) {
            context.violation(
                param = "damage-stages.$key.required-count",
                message = "Required count must be greater than 0"
            )
            return null
        }

        val countMethods = config.getSubsections("count-methods")
            .mapNotNull { Counters.compile(it, context.violationContext.with("count methods")) }
        val radius = config.getDoubleOrNull("radius") ?: DEFAULT_RADIUS

        when {
            countMethods.isEmpty() -> context.violation(
                param = "damage-stages.$key.count-methods",
                message = "A trigger stage needs at least one valid count method, or it can never end"
            )
            radius <= 0 -> context.violation(
                param = "damage-stages.$key.radius",
                message = "Radius must be greater than 0"
            )
        }

        return if (countMethods.isEmpty() || radius <= 0) null else TriggerStageMode(amount, radius, countMethods)
    }

    class TriggerStageMode(
        override val amount: Double,
        private val radius: Double,
        private val countMethods: List<Counter>
    ) : DamageStageMode(DamageStageModeFactoryTrigger) {
        // Damage never moves a trigger stage, but the hit still lands as a zero-damage
        // one, so the mob flinches and take-damage effects still run.
        override fun respondTo(event: EntityDamageEvent, player: Player?) = DamageResponse.Ignore

        override fun bind(mob: EcoMob, stage: DamageStage) {
            val accumulator = StageCountAccumulator(mob, stage, radius)

            for (counter in countMethods) {
                counter.bind(accumulator)
            }
        }

        override fun unbind() {
            for (counter in countMethods) {
                counter.unbind()
            }
        }
    }

    /**
     * Spends the counts produced by a stage's count methods.
     *
     * Counters are bound once for the whole mob type, so a count arrives knowing only
     * the player who earned it. This routes it from there to whichever mobs of that type
     * are both near the player and actually in the stage it belongs to.
     */
    private class StageCountAccumulator(
        private val mob: EcoMob,
        private val stage: DamageStage,
        private val radius: Double
    ) : Accumulator {
        override fun accept(player: Player, count: Double) {
            if (count <= 0.0) {
                return
            }

            // Nearby lookups belong to the player's own region.
            player.runOwned(mob.runtime.plugin) {
                for (entity in player.getNearbyEntities(radius, radius, radius)) {
                    val bukkitMob = entity as? Mob ?: continue

                    if (bukkitMob.ecoMobId != mob.id) {
                        continue
                    }

                    // Draining the stage and running its effects belong to the mob's
                    // region, which is the region its ticker runs on too.
                    bukkitMob.runOwned(mob.runtime.plugin) {
                        drain(bukkitMob, player, count)
                    }
                }
            }
        }

        private fun drain(bukkitMob: Mob, player: Player, count: Double) {
            val living = mob.getLivingMob(bukkitMob) ?: return
            val tracker = living.stageTracker ?: return

            // Identity, not equality: two stages configured the same way are still
            // separate stages, and only the one this accumulator belongs to advances.
            if (tracker.isFinished || tracker.stage !== stage) {
                return
            }

            // Credited before the stage is drained, so the count that ends it still
            // places the player who earned it. Counts are credited raw, the same way a
            // hits stage credits one per hit: a stage is ranked in whatever it counts.
            mob.runtime.topDamagers.credit(bukkitMob, player, count)

            if (!tracker.consume(count, player)) {
                return
            }

            // Killed through a damage event so the player is credited as the killer, and
            // so DamageStageHandler turns it into exactly the remaining health.
            // Invulnerability is cleared first, since the mob was very likely being hit
            // as the count landed. TickHandlerDamageStages catches a cancelled event.
            bukkitMob.noDamageTicks = 0
            bukkitMob.damage(1.0, player)
        }
    }
}
