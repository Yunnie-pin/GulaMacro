package id.gulamacro.plugins.constraints

import id.gulamacro.core.model.ConstraintConfig
import id.gulamacro.core.plugin.ConstraintChecker
import id.gulamacro.core.plugin.requireOneOf
import id.gulamacro.core.plugin.requireVariableName
import java.math.BigDecimal

/**
 * Params: name, op ("equals"/"not_equals"/"greater"/"less"), value (optional; missing = empty text).
 * Values that are both numbers compare as numbers. A variable never set is both empty and 0, like a new counter.
 */
class VariableConstraint(private val variables: () -> Map<String, String>) : ConstraintChecker {
    override val type = "variable"

    override fun isSatisfied(config: ConstraintConfig): Boolean {
        val actual = variables()[config.params.requireVariableName("name")]
        val expected = config.params["value"].orEmpty()
        val order = compareNumbers(actual ?: "0", expected)
        val equal = actual.orEmpty() == expected || order == 0
        return when (config.params.requireOneOf("op", setOf("equals", "not_equals", "greater", "less"))) {
            "equals" -> equal
            "not_equals" -> !equal
            "greater" -> requireNotNull(order) { NOT_NUMBERS } > 0
            else -> requireNotNull(order) { NOT_NUMBERS } < 0
        }
    }

    private fun compareNumbers(a: String, b: String): Int? {
        val left: BigDecimal = a.trim().toBigDecimalOrNull() ?: return null
        val right: BigDecimal = b.trim().toBigDecimalOrNull() ?: return null
        return left.compareTo(right)
    }

    private companion object {
        const val NOT_NUMBERS = "Only numbers can be compared with greater or less"
    }
}
