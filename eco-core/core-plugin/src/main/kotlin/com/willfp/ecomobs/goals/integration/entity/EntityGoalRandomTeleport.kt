package com.willfp.ecomobs.goals.integration.entity

import java.util.EnumSet
import java.util.logging.Logger
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.block.BlockFace
import org.bukkit.entity.Mob
import wiki.ecohub.config.Config
import wiki.ecohub.config.serial.KeyedDeserializer
import wiki.ecohub.core.platform.namespacedKeyOf
import wiki.ecohub.game.entity.ai.CustomGoal
import wiki.ecohub.game.entity.ai.GoalFlag
import wiki.ecohub.game.world.TeleportationService

class EntityGoalRandomTeleport(
    private val interval: Int,
    private val range: Int,
    private val logger: Logger
) : CustomGoal<Mob>() {
    private lateinit var mob: Mob
    private var tick = 0

    override fun initialize(mob: Mob) {
        this.mob = mob
    }

    override fun canUse(): Boolean {
        return true
    }

    override fun tick() {
        tick++

        if (tick % interval != 0) {
            return
        }

        val validLocations = mutableListOf<Location>()

        for (x in -range..range) {
            for (y in -range..range) {
                for (z in -range..range) {
                    val location = mob.location.clone().apply {
                        this.x += x
                        this.y += y
                        this.z += z
                    }
                    val block = location.block

                    // From old EcoBosses code
                    if (block.type == Material.AIR && block.getRelative(BlockFace.UP).type == Material.AIR && !(block.getRelative(
                            BlockFace.DOWN
                        ).isLiquid || block.getRelative(BlockFace.DOWN).type == Material.AIR)
                    ) {
                        validLocations.add(location)
                    }
                }
            }
        }

        if (validLocations.isEmpty()) {
            return
        }

        TeleportationService.teleport(mob, validLocations.random()).exceptionally { error ->
            logger.warning("Could not teleport mob: $error")
            false
        }
    }

    override fun getFlags(): EnumSet<GoalFlag> {
        return EnumSet.of(GoalFlag.MOVE)
    }

    class Deserializer(
        private val logger: Logger
    ) : KeyedDeserializer<EntityGoalRandomTeleport> {
        override fun getKey() = namespacedKeyOf("ecomobs", "random_teleport")

        override fun deserialize(config: Config): EntityGoalRandomTeleport {
            return EntityGoalRandomTeleport(
                config.getInt("interval").coerceAtLeast(1),
                config.getInt("range").coerceAtLeast(1),
                logger
            )
        }
    }
}
