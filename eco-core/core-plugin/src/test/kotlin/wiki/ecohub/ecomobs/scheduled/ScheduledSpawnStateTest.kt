package wiki.ecohub.ecomobs.scheduled

import wiki.ecohub.ecomobs.scheduled.service.MobPosition
import wiki.ecohub.ecomobs.scheduled.service.PointState
import wiki.ecohub.ecomobs.scheduled.service.ScheduledSpawnState
import wiki.ecohub.ecomobs.scheduled.service.ScheduledSpawnStore
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ScheduledSpawnStateTest {
    private val store = mockk<ScheduledSpawnStore>(relaxed = true)
    private val state = ScheduledSpawnState(store)
    private val position = MobPosition("world", 0, 0)

    @Test
    fun `adds up to max alive`() {
        assertTrue(state.addIfRoom("a", UUID.randomUUID(), position, maxAlive = 1, nextDue = 5))
        assertFalse(state.addIfRoom("a", UUID.randomUUID(), position, maxAlive = 1, nextDue = 5))
        assertEquals(1, state["a"].mobs.size)
    }

    @Test
    fun `free keeps later due time`() {
        val uuid = UUID.randomUUID()
        state.addIfRoom("a", uuid, position, maxAlive = 1, nextDue = 100)

        state.free("a", uuid, nextDue = 50)

        assertTrue(state["a"].mobs.isEmpty())
        assertEquals(100, state["a"].nextDue)
    }

    @Test
    fun `reset retires every mob`() {
        val uuid = UUID.randomUUID()
        state.addIfRoom("a", uuid, position, maxAlive = 1, nextDue = 1)

        assertEquals(setOf(uuid), state.reset("a"))
        assertEquals(setOf(uuid), state["a"].retired)
        assertFalse(state.onLoad("a", uuid, position, maxAlive = 1))
        assertTrue(state["a"].retired.isEmpty())
    }

    @Test
    fun `onLoad drops over-cap mobs`() {
        val kept = UUID.randomUUID()
        val extra = UUID.randomUUID()
        state.addIfRoom("a", kept, position, maxAlive = 2, nextDue = 1)
        state.addIfRoom("a", extra, position, maxAlive = 2, nextDue = 1)

        assertFalse(state.onLoad("a", extra, position, maxAlive = 1))
        assertTrue(state.onLoad("a", kept, position, maxAlive = 1))
    }

    @Test
    fun `retain drops idle points`() {
        state.delay("idle", nextDue = 10)
        state.addIfRoom("busy", UUID.randomUUID(), position, maxAlive = 1, nextDue = 1)

        state.retain(emptySet())

        assertEquals(0, state["idle"].nextDue)
        assertEquals(1, state["busy"].mobs.size)
    }

    @Test
    fun `changes save the store`() {
        state.delay("a", nextDue = 10)

        verify { store.saveAsync(any()) }
    }

    @Test
    fun `load reads the store`() {
        every { store.read() } returns mapOf("a" to PointState(nextDue = 7))

        state.load()

        assertEquals(7, state["a"].nextDue)
    }
}
