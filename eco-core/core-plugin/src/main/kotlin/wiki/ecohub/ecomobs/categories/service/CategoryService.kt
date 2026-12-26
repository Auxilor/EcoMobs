package wiki.ecohub.ecomobs.categories.service

import wiki.ecohub.ecomobs.api.category.MobCategoriesManager
import wiki.ecohub.ecomobs.core.registry.ConfigDrivenRegistry

/** The configured categories, and their spawn methods. */
class CategoryService(
    private val registry: ConfigDrivenRegistry<MobCategory>
) : MobCategoriesManager {
    override fun getCategories(): Collection<MobCategory> = registry.all()

    override fun getCategory(id: String): MobCategory? = registry.find(id)

    fun startSpawning() {
        for (category in registry.all()) {
            category.spawnMethod?.start()
        }
    }

    fun stopSpawning() {
        for (category in registry.all()) {
            category.spawnMethod?.stop()
        }
    }
}
