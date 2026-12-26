package wiki.ecohub.ecomobs.behaviours.service


/**
 * The behaviour settings, cached so the listeners don't re-read the config every time a
 * mob catches fire or gets wet.
 */
class BehaviourSettings {
    @Volatile
    var sunlightBurning: MobTypeToggle = MobTypeToggle.OFF

    /**
     * Whether only mobs from spawners are kept from burning, leaving every other mob of
     * the listed types to burn in daylight as normal.
     */
    @Volatile
    var sunlightSpawnerMobsOnly = false

    @Volatile
    var waterSensitivity: MobTypeToggle = MobTypeToggle.OFF
}
