package id.gulamacro.core.engine

import id.gulamacro.core.model.ConstraintConfig
import id.gulamacro.core.plugin.ConstraintChecker

class ConstraintEvaluator(private val checkers: Map<String, ConstraintChecker>) {

    // An unknown type fails closed: a macro must never run on a condition the app cannot check.
    fun allSatisfied(constraints: List<ConstraintConfig>): Boolean =
        constraints.all { checkers[it.type]?.isSatisfied(it) ?: false }
}
