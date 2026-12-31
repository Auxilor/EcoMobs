package wiki.ecohub.ecomobs.core

import wiki.ecohub.ecomobs.api.event.EcoMobScheduledSpawnEvent
import wiki.ecohub.ecomobs.api.mob.LivingMob
import wiki.ecohub.ecomobs.api.schedule.ScheduledPoint
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class ApiEventsTest {
    @Test
    fun `scheduled spawn carries point`() {
        val mob = mockk<LivingMob>()
        val point = ScheduledPoint(id = "arena", world = "world", x = 0.0, y = 64.0, z = 0.0, maxAlive = 1)

        val event = EcoMobScheduledSpawnEvent(mob, point)

        assertSame(mob, event.mob)
        assertSame(point, event.point)
        assertSame(EcoMobScheduledSpawnEvent.getHandlerList(), event.handlers)
    }
}
