package wiki.ecohub.ecomobs.core

import wiki.ecohub.ecomobs.api.category.MobCategoriesManager
import wiki.ecohub.ecomobs.api.mob.MobsManager
import wiki.ecohub.ecomobs.api.schedule.ScheduledSpawnsManager
import wiki.ecohub.ecomobs.api.spawner.SpawnersManager
import wiki.ecohub.ecomobs.api.stack.StacksManager
import wiki.ecohub.ecomobs.core.api.EcoMobsServices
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
