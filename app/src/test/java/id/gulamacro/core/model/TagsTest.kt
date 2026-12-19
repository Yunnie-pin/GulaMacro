package id.gulamacro.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class TagsTest {

    private fun macro(id: String, name: String, category: String?, vararg tags: String) =
        Macro(id, name, triggers = emptyList(), actions = emptyList(), category = category, tags = tags.toList())

    private val macros = listOf(
        macro("a", "Silent at night", "Sound", "Night", "home"),
        macro("b", "Low battery", "Battery", "night", " discord ", "Discord", ""),
        macro("c", "Night light", null),
    )

    private fun found(query: String, vararg tags: String) = macros.matching(query, tags.toList()).map { it.id }

    @Test
    fun `lists every tag in use once, ignoring case and stray spaces`() {
        assertEquals(listOf("discord", "home", "Night"), macros.tags())
        assertEquals(listOf("night", "discord"), macros[1].tagNames)
    }

    @Test
    fun `searches names, categories and tags`() {
        assertEquals(listOf("a", "b", "c"), found(" NIGHT "))
        assertEquals(listOf("a"), found("sound"))
        assertEquals(listOf("b"), found("disc"))
        assertEquals(emptyList<String>(), found("wifi"))
    }

    @Test
    fun `every chosen tag must match, together with the text`() {
        assertEquals(listOf("a", "b"), found("", "Night"))
        assertEquals(listOf("a"), found("", "night", "Home"))
        assertEquals(emptyList<String>(), found("battery", "home"))
    }

    @Test
    fun `an empty search shows everything`() {
        assertEquals(listOf("a", "b", "c"), found(""))
    }
}
