package wiki.ecohub.ecomobs.stages.service

import wiki.ecohub.ecomobs.core.error.LoadContext
import wiki.ecohub.config.Config

/** Reads stages of one mode from config. */
abstract class DamageStageModeFactory(val id: String) {
    /**
     * The name this mode's progress placeholders are built from, giving `%<name>%`,
     * `%max_<name>%` and `%<name>_percent%`. Null for a mode that needs none.
     *
     * They read as zero, zero and 100 while a mob is in a stage of any other mode.
     */
    open val placeholderName: String? = null

    /**
     * Read one stage of this mode from its [config].
     *
     * [key] is the stage's config key, used only to point config violations at the right
     * place. Returns null to reject the stage after reporting why through [context]: the
     * whole mob is then skipped.
     */
    abstract fun create(
        config: Config,
        key: Int,
        context: LoadContext
    ): DamageStageMode?
}
