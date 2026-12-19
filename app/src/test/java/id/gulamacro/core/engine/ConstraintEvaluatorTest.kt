package id.gulamacro.core.engine

import id.gulamacro.core.model.ConstraintConfig
import id.gulamacro.core.plugin.ConstraintChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
        assertNull(evaluator.firstUnmet(emptyList()))
    }

    @Test
    fun `all passing constraints are satisfied`() {
        assertNull(evaluator.firstUnmet(listOf(ConstraintConfig("pass"), ConstraintConfig("pass"))))
    }

    @Test
    fun `one failing constraint fails the whole set`() {
        assertEquals("fail", evaluator.firstUnmet(listOf(ConstraintConfig("pass"), ConstraintConfig("fail")))?.type)
    }

    @Test
    fun `unknown constraint type fails closed`() {
        assertEquals("missing", evaluator.firstUnmet(listOf(ConstraintConfig("missing")))?.type)
    }

    @Test
    fun `invalid params fail closed`() {
        assertEquals("invalid", evaluator.firstUnmet(listOf(ConstraintConfig("pass"), ConstraintConfig("invalid")))?.type)
    }
}
