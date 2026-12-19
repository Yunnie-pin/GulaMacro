package id.gulamacro.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CategoriesTest {

    private fun macro(id: String, category: String?) =
        Macro(id, id, triggers = emptyList(), actions = emptyList(), category = category)

    private val macros = listOf(
        macro("a", null),
        macro("b", "Night"),
        macro("c", "battery"),
        macro("d", " Battery "),
        macro("e", "  "),
    )

    @Test
    fun `groups are alphabetical, ignore case and end with macros without a category`() {
        assertEquals(
            listOf("battery" to listOf("c", "d"), "Night" to listOf("b"), null to listOf("a", "e")),
            macros.byCategory().map { group -> group.category to group.macros.map { it.id } },
        )
    }

    @Test
    fun `lists every category in use once`() {
        assertEquals(listOf("battery", "Night"), macros.categories())
    }

    @Test
    fun `a typed name joins the category that is already there`() {
        val existing = listOf("Battery")

        assertEquals("Battery", existing.existingOrNew(" battery "))
        assertEquals("Work", existing.existingOrNew("Work "))
        assertNull(existing.existingOrNew("  "))
    }
}
