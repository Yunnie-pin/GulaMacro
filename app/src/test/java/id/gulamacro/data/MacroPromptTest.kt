package id.gulamacro.data

import id.gulamacro.core.model.ActionConfig
import id.gulamacro.ui.catalog.Field
import id.gulamacro.ui.catalog.PluginCatalog
import id.gulamacro.ui.catalog.PluginKind
import id.gulamacro.ui.catalog.PluginSpec
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MacroPromptTest {

    private val template = File("src/main/res/raw/macro_prompt.txt").readText()

    private val sections = mapOf(
        PluginKind.TRIGGER to template.substringAfter("\nTriggers:").substringBefore("\nConstraints,"),
        PluginKind.CONSTRAINT to template.substringAfter("\nConstraints,").substringBefore("\nActions:"),
        PluginKind.ACTION to template.substringAfter("\nActions:").substringBefore("\nRequest:"),
    )

    private fun lineOf(spec: PluginSpec) =
        sections.getValue(spec.kind).lines().firstOrNull { it.startsWith("- ${spec.type}:") }.orEmpty()

    @Test
    fun `describes every plugin with all its params, choices and data`() = PluginCatalog.all.forEach { spec ->
        val line = lineOf(spec)
        val choices = spec.fields.filterIsInstance<Field.Options>().flatMap { it.choices }.map { it.value }
        val expected = spec.fields.map { it.key } + choices + spec.data.map { "{trigger.$it}" }

        assertTrue("${spec.kind} ${spec.type} is missing", line.isNotEmpty())
        expected.forEach { assertTrue("${spec.kind} ${spec.type}: $it", it in line) }
    }

    @Test
    fun `names no plugin the app does not have`() = sections.forEach { (kind, text) ->
        val named = text.lines().filter { it.startsWith("- ") }.map { it.removePrefix("- ").substringBefore(":") }

        assertEquals(PluginCatalog.all.filter { it.kind == kind }.map { it.type }.toSet(), named.toSet())
    }

    @Test
    fun `its example is a macro the app accepts`() {
        val example = MacroText.read(template.substringAfter("Example:").substringBefore("Rules:"))

        assertEquals(null, PluginCatalog.problemIn(example))
        assertTrue(example.actions.any { it.type == ActionConfig.IF })
    }

    @Test
    fun `a change comes with the macro and ends with the request`() {
        val prompt = MacroPrompt(template).change("""{"name":"Night"}""", " Make it 23:00 ", "English")

        assertTrue("""{"name":"Night"}""" in prompt.substringAfter("\nRequest:"))
        assertTrue(prompt.trimEnd().endsWith("\n\nMake it 23:00"))
    }

    @Test
    fun `asking why comes with the macro, the run and the language`() {
        val prompt = whyPrompt("{macro}", "failed at notify: no", "Indonesian")

        listOf("{macro}", "failed at notify: no", "Explain in Indonesian").forEach { assertTrue(it, it in prompt) }
    }

    @Test
    fun `puts the request last and keeps its text as it is`() {
        val prompt = MacroPrompt(template).ask("  Say {language} and \$1 at 7  ", "Indonesian")

        assertTrue(prompt.trimEnd().endsWith("Request:\nSay {language} and \$1 at 7"))
        assertTrue("all texts in Indonesian." in prompt)
        assertFalse("{request}" in prompt)
    }
}
