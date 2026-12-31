package wiki.ecohub.ecomobs.stages.service

/** Every damage stage mode. */
object DamageStageModes {
    private val modes = listOf(
        DamageStageModeFactoryHealth,
        DamageStageModeFactoryHits,
        DamageStageModeFactoryTrigger
    )

    fun all(): List<DamageStageModeFactory> = modes

    fun find(id: String): DamageStageModeFactory? = modes.firstOrNull { it.id == id }
}
