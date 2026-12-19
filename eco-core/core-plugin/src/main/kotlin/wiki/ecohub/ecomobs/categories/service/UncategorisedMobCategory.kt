package wiki.ecohub.ecomobs.categories.service

/**
 * The category of mobs that don't set one: they never spawn naturally and aren't persistent.
 *
 * It is never registered, so it never appears among the configured categories.
 */
object UncategorisedMobCategory : MobCategory("none", false, { emptyList() })
