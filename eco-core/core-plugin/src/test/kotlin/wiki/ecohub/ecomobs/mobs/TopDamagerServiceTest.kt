package wiki.ecohub.ecomobs.mobs

import wiki.ecohub.ecomobs.mobs.service.TopDamagerService
import io.mockk.every
import io.mockk.mockk
import java.util.UUID
import org.bukkit.entity.Mob
import org.bukkit.entity.Player
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TopDamagerServiceTest {
    private val service = TopDamagerService { 3 }
    private val mob = mockk<Mob> { every { uniqueId } returns UUID.randomUUID() }

    private fun player(): Player = mockk { every { uniqueId } returns UUID.randomUUID() }

    @Test
    fun `damage adds up per player`() {
        val player = player()

        service.credit(mob, player, 2.0)
        service.credit(mob, player, 3.0)

        assertEquals(5.0, service.getDamagers(mob).single().damage)
    }

    @Test
    fun `damagers sorted by damage`() {
        val low = player()
        val high = player()

        service.credit(mob, low, 1.0)
        service.credit(mob, high, 4.0)

        assertEquals(listOf(high.uniqueId, low.uniqueId), service.getDamagers(mob).map { it.uuid })
        assertEquals(high.uniqueId, service.getLastDamager(mob))
    }

    @Test
    fun `non-positive damage ignored`() {
        service.credit(mob, player(), 0.0)

        assertTrue(service.getDamagers(mob).isEmpty())
        assertNull(service.getLastDamager(mob))
    }

    @Test
    fun `forget clears the mob`() {
        service.credit(mob, player(), 1.0)

        service.forget(mob.uniqueId)

        assertTrue(service.getDamagers(mob).isEmpty())
        assertNull(service.getLastDamager(mob))
    }
}
