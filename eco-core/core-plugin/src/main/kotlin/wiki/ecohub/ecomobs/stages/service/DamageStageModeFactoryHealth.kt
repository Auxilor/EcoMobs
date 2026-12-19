package wiki.ecohub.ecomobs.stages.service

import wiki.ecohub.ecomobs.core.error.LoadContext
import org.bukkit.entity.Player
import org.bukkit.event.entity.EntityDamageEvent
import wiki.ecohub.config.Config

/**
 * A pool of damage. Every point of damage from any source drains it, whoever or
 * whatever dealt it.
 */
object DamageStageModeFactoryHealth : DamageStageModeFactory("health") {
    override fun create(
        config: Config,
        key: Int,
        context: LoadContext
    ): DamageStageMode? {
        val amount = config.getDouble("health")

        if (amount <= 0) {
            context.violation(param = "damage-stages.$key.health", message = "Stage health must be greater than 0")
        }

        return if (amount > 0) HealthStageMode(amount) else null
    }

    class HealthStageMode(
        override val amount: Double
    ) : DamageStageMode(DamageStageModeFactoryHealth) {
        override fun respondTo(event: EntityDamageEvent, player: Player?): DamageResponse {
            val damage = event.finalDamage

            if (damage <= 0.0) {
                return DamageResponse.Block
            }

            return DamageResponse.Drain(damage)
        }
    }
}
