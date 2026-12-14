package com.willfp.ecomobs.api

import com.willfp.ecomobs.api.category.MobCategoriesManager
import com.willfp.ecomobs.api.mob.MobsManager
import com.willfp.ecomobs.api.schedule.ScheduledSpawnsManager
import com.willfp.ecomobs.api.spawner.SpawnersManager
import com.willfp.ecomobs.api.stack.StacksManager
import org.bukkit.Bukkit

/** The EcoMobs API, registered with Bukkit's services manager while EcoMobs is enabled. */
interface EcoMobsApi {
    /** The configured mobs, and the mobs of theirs alive in the world. */
    val mobs: MobsManager

    /** The configured mob categories. */
    val categories: MobCategoriesManager

    /** Spawner blocks and spawner items. */
    val spawners: SpawnersManager

    /** Mob stacking. */
    val stacks: StacksManager

    /** The mobs that spawn on a schedule. */
    val schedules: ScheduledSpawnsManager

    /**
     * Static access to the registered API.
     */
    companion object {
        /** The registered API, or null while EcoMobs is not enabled. */
        @JvmStatic
        fun get(): EcoMobsApi? = Bukkit.getServicesManager().load(EcoMobsApi::class.java)
    }
}
