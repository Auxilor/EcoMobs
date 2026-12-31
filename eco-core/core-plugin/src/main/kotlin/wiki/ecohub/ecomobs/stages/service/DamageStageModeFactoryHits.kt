package wiki.ecohub.ecomobs.stages.service

import wiki.ecohub.ecomobs.core.error.LoadContext
import org.bukkit.entity.Player
import org.bukkit.event.entity.EntityDamageEvent
import wiki.ecohub.config.Config

/**
 * A fixed number of hits, whatever the weapon.
 */
object DamageStageModeFactoryHits : DamageStageModeFactory("hits") {
    override val placeholderName = "hits"

    override fun create(
        config: Config,
        key: Int,
        context: LoadContext
    ): DamageStageMode? {
        val amount = config.getInt("required-hits")

        if (amount < 1) {
            context.violation(param = "damage-stages.$key.required-hits", message = "Required hits must be at least 1")
            return null
        }

        return HitsStageMode(amount.toDouble(), config.getBool("player-only"))
    }

    class HitsStageMode(
        override val amount: Double,
        private val playerOnly: Boolean
    ) : DamageStageMode(DamageStageModeFactoryHits) {
        /**
         * Flat 1.0 regardless of finalDamage, so a hits stage with player-only: false
         * burns down just as fast from repeated fire/lava ticks as from player hits.
         */
        override fun respondTo(event: EntityDamageEvent, player: Player?): DamageResponse {
            if (playerOnly && player == null) {
                return DamageResponse.Block
            }

            return DamageResponse.Drain(1.0)
        }
    }
}
