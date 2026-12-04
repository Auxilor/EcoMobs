package com.willfp.ecomobs.core

import com.willfp.ecomobs.api.category.MobCategoriesManager
import com.willfp.ecomobs.api.mob.MobsManager
import com.willfp.ecomobs.core.api.EcoMobsServices
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class EcoMobsServicesTest {
    @Test
    fun `exposes the managers`() {
        val mobs = mockk<MobsManager>()
        val categories = mockk<MobCategoriesManager>()

        val services = EcoMobsServices(mobs, categories)

        assertSame(mobs, services.mobs)
        assertSame(categories, services.categories)
    }
}
