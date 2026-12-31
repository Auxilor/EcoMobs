package wiki.ecohub.ecomobs.core

import wiki.ecohub.ecomobs.core.error.LoadContext
import wiki.ecohub.ecomobs.core.error.LoadReport
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import wiki.ecohub.config.ConfigViolation
import wiki.ecohub.config.ViolationContext

class LoadContextTest {
    private val violations = mockk<ViolationContext>(relaxed = true)
    private val report = LoadReport()
    private val context = LoadContext(violations, report)

    @Test
    fun `missing value is reported`() {
        assertNull(context.required<String>(value = null, param = "mob", message = "Invalid mob"))

        assertEquals(1, report.violationCount)
        verify { violations.log(any<ConfigViolation>()) }
    }

    @Test
    fun `present value passes through`() {
        assertEquals("zombie", context.required(value = "zombie", param = "mob", message = "Invalid mob"))

        assertEquals(0, report.violationCount)
    }

    @Test
    fun `quiet report still counts`() {
        report.quiet = true

        context.violation(param = "mob", message = "Invalid mob")

        assertEquals(1, report.violationCount)
        verify(exactly = 0) { violations.log(any<ConfigViolation>()) }
    }

    @Test
    fun `summary counts violations`() {
        report.recordLoaded("mobs", 3)
        context.violation(param = "mob", message = "Invalid mob")

        assertEquals("Loaded 3 mobs (1 violation - see above)", report.summary())
    }
}
