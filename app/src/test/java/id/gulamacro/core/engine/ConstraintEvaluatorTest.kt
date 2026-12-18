package id.gulamacro.core.engine

import id.gulamacro.core.model.ConstraintConfig
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConstraintEvaluatorTest {

    private val pass = FakeConstraintChecker("pass", satisfied = true)
    private val fail = FakeConstraintChecker("fail", satisfied = false)
    private val evaluator = ConstraintEvaluator(listOf(pass, fail).associateBy { it.type })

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
}
