package wiki.ecohub.ecomobs.api.category

/** The configured mob categories. */
interface MobCategoriesManager {
    /** Every category, sorted by ID. */
    fun getCategories(): Collection<MobCategory>

    /** The category with [id], or null if there is none. */
    fun getCategory(id: String): MobCategory?
}
