package wiki.ecohub.ecomobs.categories.service.spawning

/** Never spawns anything. */
object SpawnMethodNone : SpawnMethod() {
    override fun onStart() = Unit

    override fun onStop() = Unit
}
