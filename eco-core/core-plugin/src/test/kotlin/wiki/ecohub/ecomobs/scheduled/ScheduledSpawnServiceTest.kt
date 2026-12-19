package wiki.ecohub.ecomobs.scheduled

import wiki.ecohub.ecomobs.mobs.service.EcoMob
import wiki.ecohub.ecomobs.mobs.service.MobService
import wiki.ecohub.ecomobs.scheduled.service.MobPosition
import wiki.ecohub.ecomobs.scheduled.service.ScheduledPoint
import wiki.ecohub.ecomobs.scheduled.service.ScheduledSpawn
import wiki.ecohub.ecomobs.scheduled.service.ScheduledSpawnService
import wiki.ecohub.ecomobs.scheduled.service.ScheduledSpawnState
import io.mockk.every
import io.mockk.mockk
import java.util.UUID
import org.bukkit.util.Vector
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ScheduledSpawnServiceTest {
    private val point = ScheduledPoint(
        mobId = "boss",
        id = "arena",
        worldName = "world",
        position = Vector(1.0, 2.0, 3.0),
        maxAlive = 2
    )
    private val state = ScheduledSpawnState(mockk(relaxed = true))
    private val mobs = mockk<MobService> {
        every { getMob(any<String>()) } returns null
        every { getMob("boss") } returns mockk<EcoMob> {
            every { scheduledSpawn } returns mockk<ScheduledSpawn> { every { points } returns listOf(point) }
        }
    }
    private val service = ScheduledSpawnService(mobs, state)

    @Test
    fun `points map to the api`() {
        val api = service.getPoints("boss").single()

        assertEquals("arena", api.id)
        assertEquals("world", api.world)
        assertEquals(3.0, api.z)
        assertEquals(2, api.maxAlive)
    }

    @Test
    fun `status counts alive mobs`() {
        state.addIfRoom(point.key, UUID.randomUUID(), MobPosition("world", 0, 0), maxAlive = 2, nextDue = 9)

        val status = service.getStatus(mobId = "boss", pointId = "arena")

        assertEquals(1, status?.alive)
        assertEquals(9L, status?.nextDue)
    }

    @Test
    fun `unknown point has no status`() {
        assertNull(service.getStatus(mobId = "boss", pointId = "nowhere"))
        assertNull(service.getStatus(mobId = "ghost", pointId = "arena"))
        assertTrue(service.getPoints("ghost").isEmpty())
    }
}
