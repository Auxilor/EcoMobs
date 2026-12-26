package wiki.ecohub.ecomobs.stages.integration

import wiki.ecohub.ecomobs.core.error.LoadContext
import wiki.ecohub.ecomobs.stages.service.DamageStage
import wiki.ecohub.ecomobs.stages.service.DamageStageModes
import wiki.ecohub.config.Config
import wiki.ecohub.rules.effect.Effects

/** Reads the `damage-stages` section of a mob config. */
object DamageStageLoader {
    /** The stages in key order, or null if any of them is invalid. */
    fun load(config: Config, context: LoadContext): List<DamageStage>? {
        val stages = mutableListOf<DamageStage>()

        val keys = config.getSubsection("damage-stages")
            .getKeys(false)
            .mapNotNull { it.toIntOrNull() }
            .sorted()

        for (key in keys) {
            stages += loadStage(config.getSubsection("damage-stages.$key"), key, context) ?: return null
        }

        return stages
    }

    private fun loadStage(config: Config, key: Int, context: LoadContext): DamageStage? {
        val factory = context.required(
            value = DamageStageModes.find(config.getString("mode").lowercase()),
            param = "damage-stages.$key.mode",
            message = "Invalid damage stage mode"
        )

        val stageContext = context.with("damage stages").with(key.toString())
        val effectsContext = stageContext.violationContext
        val mode = factory?.create(config, key, stageContext)

        return mode?.let { stageMode ->
            DamageStage(
                mode = stageMode,
                startEffects = Effects.compileChain(
                    config.getSubsections("start-effects"),
                    effectsContext.with("start effects")
                ),
                endEffects = Effects.compileChain(
                    config.getSubsections("end-effects"),
                    effectsContext.with("end effects")
                )
            )
        }
    }
}
