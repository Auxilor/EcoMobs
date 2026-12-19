package wiki.ecohub.ecomobs.mobs.ui

import wiki.ecohub.ecomobs.mobs.service.BossBarOptions
import wiki.ecohub.ecomobs.mobs.service.LivingMob
import wiki.ecohub.ecomobs.mobs.service.TickHandler
import java.util.concurrent.ConcurrentHashMap
import net.kyori.adventure.bossbar.BossBar
import org.bukkit.entity.EntityType
import org.bukkit.entity.Player
import wiki.ecohub.core.plugin.EcoPlugin
import wiki.ecohub.game.entity.getAttributeValue
import wiki.ecohub.ui.display.bossbar.SharedBossBar
import wiki.ecohub.ui.text.toComponent

private val warnedTypes = ConcurrentHashMap.newKeySet<EntityType>()

private const val UPDATE_TICKS = 5

private const val VIEWER_TICKS = 40

/**
 * Shows the mob's health as a boss bar to players within the configured radius. The bar updates
 * every quarter second, and who sees it every two seconds.
 */
class TickHandlerBossBar(
    private val plugin: EcoPlugin,
    rawDisplayName: String,
    private val options: BossBarOptions
) : TickHandler {
    private val shared = SharedBossBar(
        plugin,
        BossBar.bossBar(rawDisplayName.toComponent(), 1f, options.color, options.style)
    )

    override fun tick(mob: LivingMob, tick: Int) {
        if (tick % UPDATE_TICKS != 0) {
            return
        }

        val entity = mob.entity
        val maxHealth = entity.getAttributeValue("minecraft:max_health")

        if (maxHealth == null) {
            if (warnedTypes.add(entity.type)) {
                plugin.logger.warning("${entity.type} has no max health, so its boss bar is not shown")
            }
            return
        }

        shared.bar.name(mob.displayName.toComponent())
        shared.bar.progress((entity.health / maxHealth).coerceAtMost(1.0).toFloat())

        if (tick % VIEWER_TICKS == 0) {
            shared.showTo(
                entity.getNearbyEntities(options.radius, options.radius, options.radius).filterIsInstance<Player>()
            )
        }
    }

    override fun onRemove(mob: LivingMob, tick: Int) {
        shared.hideAll()
    }
}
