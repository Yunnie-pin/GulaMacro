package id.gulamacro.plugins.actions

import id.gulamacro.core.model.ActionConfig
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class VariableActionsTest {

    private val calls = mutableListOf<Pair<String, Any>>()
    private val setVariable = SetVariableAction { name, value -> calls += name to value }
    private val increment = IncrementVariableAction { name, by -> calls += name to by }

    @Test
    fun `set passes the value, or empty text without one`() = runTest {
        setVariable.execute(ActionConfig("set_variable", mapOf("name" to "place", "value" to "home")))
        setVariable.execute(ActionConfig("set_variable", mapOf("name" to "place")))

        assertEquals(listOf<Pair<String, Any>>("place" to "home", "place" to ""), calls)
    }

    @Test
    fun `increment accepts negative numbers`() = runTest {
        increment.execute(ActionConfig("increment_variable", mapOf("name" to "count", "by" to "-2")))

        assertEquals(listOf<Pair<String, Any>>("count" to -2L), calls)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects a name that cannot be used in text`() = runTest {
        setVariable.execute(ActionConfig("set_variable", mapOf("name" to "my var")))
    }
}
