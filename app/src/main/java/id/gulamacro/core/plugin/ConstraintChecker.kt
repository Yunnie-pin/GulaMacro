package id.gulamacro.core.plugin

import id.gulamacro.core.model.ConstraintConfig

interface ConstraintChecker {
    val type: String

    fun isSatisfied(config: ConstraintConfig): Boolean
}
