package com.willfp.ecomobs.mobs.service

import com.willfp.ecomobs.api.mob.MobsManager
import com.willfp.ecomobs.categories.service.MobCategory
import com.willfp.ecomobs.core.registry.ConfigDrivenRegistry
import org.bukkit.entity.Mob

/** The configured mobs, and the lookups from a world entity to its mob. */
class MobService(
    private val registry: ConfigDrivenRegistry<EcoMob>
) : MobsManager {
    override fun getMobs(): Collection<EcoMob> = registry.all()

    override fun getMob(id: String): EcoMob? = registry.find(id)

    override fun getMob(entity: Mob): EcoMob? = entity.ecoMobId?.let { registry.find(it) }

    override fun getLivingMob(entity: Mob): LivingMob? = getMob(entity)?.getLivingMob(entity)

    fun inCategory(category: MobCategory): List<EcoMob> =
        registry.all().filter { it.category.id == category.id }

    /** Every mob with scheduled spawning. */
    fun scheduled(): List<EcoMob> = registry.all().filter { it.scheduledSpawn != null }
}
