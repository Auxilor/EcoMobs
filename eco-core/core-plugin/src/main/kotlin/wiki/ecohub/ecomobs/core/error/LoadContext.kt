package wiki.ecohub.ecomobs.core.error

import wiki.ecohub.config.ConfigViolation
import wiki.ecohub.config.ViolationContext

/**
 * Handed to a loader for one config file. Every rejected value goes through here:
 * skipping without reporting is not permitted, because a typo that silently
 * deletes behaviour is indistinguishable from working config.
 */
class LoadContext(
    /**
     * Exposed so loaders can hand it to libreforge's own compilers.
     *
     * Constructing a fresh one instead would report violations against the wrong
     * file, which is worse than not reporting them at all.
     */
    val violationContext: ViolationContext,
    private val report: LoadReport
) {
    /** Reports a problem with [param] and counts it towards the startup summary. */
    fun violation(param: String, message: String) {
        report.recordViolation()
        if (!report.quiet) {
            violationContext.log(ConfigViolation(param, message))
        }
    }

    /** @return [value], or null after reporting [message] if it was null. */
    fun <T : Any> required(value: T?, param: String, message: String): T? {
        if (value == null) {
            violation(param, message)
        }
        return value
    }

    /** @return A context scoped to a nested config section, for clearer paths. */
    fun with(section: String): LoadContext = LoadContext(violationContext.with(section), report)
}
