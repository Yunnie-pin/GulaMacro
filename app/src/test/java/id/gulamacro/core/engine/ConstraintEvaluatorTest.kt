package id.gulamacro.core.engine

import id.gulamacro.core.model.ConstraintConfig
import id.gulamacro.core.plugin.ConstraintChecker
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConstraintEvaluatorTest {

    private val pass = FakeConstraintChecker("pass", satisfied = true)
    private val fail = FakeConstraintChecker("fail", satisfied = false)
    private val invalid = object : ConstraintChecker {
        override val type = "invalid"
        override fun isSatisfied(config: ConstraintConfig): Boolean = throw IllegalArgumentException("bad params")
    }
    private val evaluator = ConstraintEvaluator(listOf(pass, fail, invalid).associateBy { it.type })

    @Test
    fun `no constraints means satisfied`() {
        assertTrue(evaluator.allSatisfied(emptyList()))
    }

    @Test
    fun `all passing constraints are satisfied`() {
        assertTrue(evaluator.allSatisfied(listOf(ConstraintConfig("pass"), ConstraintConfig("pass"))))
    }

    @Test
    fun `one failing constraint fails the whole set`() {
        assertFalse(evaluator.allSatisfied(listOf(ConstraintConfig("pass"), ConstraintConfig("fail"))))
    }

    @Test
    fun `unknown constraint type fails closed`() {
        assertFalse(evaluator.allSatisfied(listOf(ConstraintConfig("missing"))))
    }

    @Test
    fun `invalid params fail closed`() {
        assertFalse(evaluator.allSatisfied(listOf(ConstraintConfig("pass"), ConstraintConfig("invalid"))))
    }
}
