package id.gulamacro.core.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class SubstitutionTest {

    private fun replace(text: String, vararg values: Pair<String, String>) =
        mapOf("text" to text).substitute(mapOf(*values)).getValue("text")

    @Test
    fun `replaces every known name`() {
        assertEquals("3 of 5 (3)", replace("{count} of { total } ({count})", "count" to "3", "total" to "5"))
        assertEquals("80%", replace("{trigger.percent}%", "trigger.percent" to "80"))
    }

    @Test
    fun `unknown names and plain braces stay as written`() {
        assertEquals("{missing} {} {", replace("{missing} {} {", "count" to "3"))
    }

    @Test
    fun `inserted values are taken literally`() {
        assertEquals("\$1 {b}", replace("{a}", "a" to "\$1 {b}", "b" to "no"))
    }
}
