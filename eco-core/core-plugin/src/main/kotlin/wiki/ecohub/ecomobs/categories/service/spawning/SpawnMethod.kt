package wiki.ecohub.ecomobs.categories.service.spawning

/** How the mobs in a category spawn naturally. */
abstract class SpawnMethod {
    private var isStarted = false

    fun start() {
        check(!isStarted) { "Already started!" }

        isStarted = true

        onStart()
    }

    fun stop() {
        if (!isStarted) {
            return
        }

        isStarted = false

        onStop()
    }

    protected abstract fun onStart()

    protected abstract fun onStop()
}
