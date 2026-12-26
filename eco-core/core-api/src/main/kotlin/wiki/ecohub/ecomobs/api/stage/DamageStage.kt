package wiki.ecohub.ecomobs.api.stage

/** One phase of a staged fight. */
interface DamageStage {
    /** The ID of the mode the stage is drained in, such as `health`, `hits` or `trigger`. */
    val modeId: String

    /** How much the stage takes before it ends, in whatever its mode counts. */
    val amount: Double
}
