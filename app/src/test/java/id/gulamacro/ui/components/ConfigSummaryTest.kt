package id.gulamacro.ui.components

import id.gulamacro.R
import id.gulamacro.ui.catalog.PluginCatalog
import id.gulamacro.ui.catalog.PluginKind
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

class ConfigSummaryTest {

    private val english = File("src/main/res/values/strings.xml").readText()
    private val indonesian = File("src/main/res/values-in/strings.xml").readText()

    private fun format(kind: PluginKind, type: String): String? =
        PluginCatalog.find(kind, type)!!.summary?.let { text(it, english) }

    private fun text(id: Int, strings: String): String? {
        val name = R.string::class.java.fields.first { it.getInt(null) == id }.name
        return Regex("<string name=\"$name\".*?>(.*)</string>").find(strings)?.groupValues?.get(1)
    }

    @Test
    fun `puts values into words with their unit`() {
        assertEquals("Below 40%", joinDetails(format(PluginKind.CONSTRAINT, "battery_level"), listOf("Below", "40")))
        assertEquals("300 ms", joinDetails(format(PluginKind.ACTION, "vibrate"), listOf("300")))
        assertEquals("21:00–06:00", joinDetails(format(PluginKind.CONSTRAINT, "time_range"), listOf("21:00", "06:00")))
        assertEquals("Leave 1.5,2.5 (200 m)", joinDetails(format(PluginKind.TRIGGER, "location"), listOf("1.5,2.5", "200", "Leave")))
    }

    @Test
    fun `triggers with every combination of their values are told together`() {
        assertEquals(
            listOf(listOf("Home", "Connected / Disconnected")),
            mergeAlike(listOf(listOf("Home", "Connected"), listOf("Home", "Disconnected"))),
        )
        val everyDevice = listOf("Buds", "Car", "Watch").flatMap { listOf(listOf(it, "Connected"), listOf(it, "Disconnected")) }
        assertEquals(listOf(listOf("Buds +2", "Connected / Disconnected")), mergeAlike(everyDevice))
        assertEquals(listOf(listOf("Home", null)), mergeAlike(listOf(listOf("Home", null), listOf("Home", null))))
    }

    @Test
    fun `triggers stay apart when telling them together would change their meaning`() {
        val twoValues = listOf(listOf("Home", "Connected"), listOf("Office", "Disconnected"))
        val anyApp = listOf(listOf("Chat", null), listOf(null, null))

        assertEquals(twoValues, mergeAlike(twoValues))
        assertEquals(anyApp, mergeAlike(anyApp))
    }

    @Test
    fun `the macro list leaves out coordinates`() {
        val format = text(PluginCatalog.find(PluginKind.TRIGGER, "location")!!.briefSummary!!, english)

        assertEquals("Leave", joinDetails(format, listOf("1.5,2.5", "200", "Leave")))
    }

    @Test
    fun `an empty variable value stays visible as empty quotes`() {
        assertEquals("count Is not “”", joinDetails(format(PluginKind.CONSTRAINT, "variable"), listOf("count", "Is not", null)))
    }

    @Test
    fun `values without a format are listed and missing ones left out`() {
        assertEquals("Home, Connected", joinDetails(null, listOf("Home", null, "Connected")))
    }

    @Test
    fun `a step without values has no details`() {
        assertEquals("", joinDetails("%1\$s ms", listOf(null)))
        assertEquals("", joinDetails(null, emptyList()))
    }

    @Test
    fun `every format uses each field of its step exactly once`() {
        PluginCatalog.all.filter { it.summary != null }.forEach { spec ->
            // A format without words has no translation.
            listOf(text(spec.summary!!, english)!!, text(spec.summary, indonesian)).filterNotNull().forEach { format ->
                val used = Regex("%(\\d)\\\$s").findAll(format).map { it.groupValues[1].toInt() }.toList()
                assertEquals(spec.type, spec.fields.indices.map { it + 1 }, used.sorted())
            }
        }
    }
}
