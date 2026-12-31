package wiki.ecohub.ecomobs.categories

import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Test
import wiki.ecohub.config.Config
import wiki.ecohub.ecomobs.categories.integration.CategoryLoader

class CategoryLoaderTest {
    @Test
    fun `non-spawning categories start`() {
        val loader = CategoryLoader(mockk(relaxed = true))
        val config = mockk<Config>(relaxed = true) {
            every { getString("spawning.type") } returns "none"
        }

        val spawnMethods = listOf("first", "second").mapNotNull { id ->
            loader.load(id, config, mockk(relaxed = true))?.spawnMethod
        }

        assertDoesNotThrow { spawnMethods.forEach { it.start() } }
    }
}
