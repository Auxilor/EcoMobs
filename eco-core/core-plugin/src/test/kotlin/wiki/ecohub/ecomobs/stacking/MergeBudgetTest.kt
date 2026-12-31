package wiki.ecohub.ecomobs.stacking

import wiki.ecohub.ecomobs.stacking.service.MergeBudget
import wiki.ecohub.ecomobs.stacking.service.StackSettings
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MergeBudgetTest {
    private fun budget(perTick: Int) = MergeBudget(mockk<StackSettings> { every { maxMergesPerTick } returns perTick })

    @Test
    fun `spends down to zero`() {
        val budget = budget(2).apply { refill() }

        assertTrue(budget.take())
        assertTrue(budget.take())
        assertFalse(budget.take())
        assertFalse(budget.hasRemaining())
    }

    @Test
    fun `refill restores the budget`() {
        val budget = budget(1).apply { refill() }
        budget.take()

        budget.refill()

        assertTrue(budget.take())
    }

    @Test
    fun `zero means no limit`() {
        val budget = budget(0)

        repeat(10) { assertTrue(budget.take()) }
        assertTrue(budget.hasRemaining())
    }
}
