package com.willfp.ecomobs.core

import com.willfp.ecomobs.api.category.MobCategoriesManager
import com.willfp.ecomobs.api.mob.MobsManager
import com.willfp.ecomobs.api.schedule.ScheduledSpawnsManager
import com.willfp.ecomobs.api.spawner.SpawnersManager
import com.willfp.ecomobs.api.stack.StacksManager
import com.willfp.ecomobs.core.api.EcoMobsServices
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class EcoMobsServicesTest {
    @Test
    fun `exposes the managers`() {
        val mobs = mockk<MobsManager>()
        val categories = mockk<MobCategoriesManager>()
        val spawners = mockk<SpawnersManager>()
        val stacks = mockk<StacksManager>()
        val schedules = mockk<ScheduledSpawnsManager>()

        val services = EcoMobsServices(mobs, categories, spawners, stacks, schedules)

        assertSame(mobs, services.mobs)
        assertSame(categories, services.categories)
        assertSame(spawners, services.spawners)
        assertSame(stacks, services.stacks)
        assertSame(schedules, services.schedules)
    }
}
