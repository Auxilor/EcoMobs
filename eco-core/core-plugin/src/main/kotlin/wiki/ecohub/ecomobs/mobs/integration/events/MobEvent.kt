package wiki.ecohub.ecomobs.mobs.integration.events

import org.bukkit.event.Listener

/** Something that happens to a mob, which runs the effects set under `effects.<config key>`. */
open class MobEvent(
    val id: String
) : Listener {
    val configKey = id.replace(oldValue = "_", newValue = "-")
}
