package id.gulamacro.core.engine

import id.gulamacro.core.model.ConstraintConfig
import id.gulamacro.core.plugin.ConstraintChecker

class ConstraintEvaluator(private val checkers: Map<String, ConstraintChecker>) {

    // Unknown types and invalid params fail closed: a macro must never run on a condition the app cannot check.
    fun allSatisfied(constraints: List<ConstraintConfig>): Boolean = constraints.all { config ->
        try {
            isSatisfied(config)
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    /** @throws IllegalArgumentException when the app cannot check [config]. */
    fun isSatisfied(config: ConstraintConfig): Boolean =
        requireNotNull(checkers[config.type]) { "Unknown condition type '${config.type}'" }.isSatisfied(config)
}
