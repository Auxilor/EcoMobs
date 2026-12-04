package com.willfp.ecomobs.behaviours.service


/**
 * The behaviour settings, cached so the listeners don't re-read the config every time a
 * mob catches fire or gets wet.
 */
class BehaviourSettings {
    @Volatile
    var sunlightBurning: MobTypeToggle = MobTypeToggle.OFF

    @Volatile
    var waterSensitivity: MobTypeToggle = MobTypeToggle.OFF
}
