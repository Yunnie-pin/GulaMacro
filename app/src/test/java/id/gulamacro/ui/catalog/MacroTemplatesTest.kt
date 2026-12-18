package id.gulamacro.ui.catalog

import org.junit.Assert.assertTrue
import org.junit.Test

class MacroTemplatesTest {

    private val text: (Int) -> String = { "Text $it" }

    @Test
    fun `every template only uses catalog plugins with valid params`() {
        MacroTemplates.all.map { it.toMacro(text) }.forEach { macro ->
            val configs = macro.triggers.map { Triple(PluginKind.TRIGGER, it.type, it.params) } +
                macro.constraints.map { Triple(PluginKind.CONSTRAINT, it.type, it.params) } +
                macro.actions.map { Triple(PluginKind.ACTION, it.type, it.params) }
            configs.forEach { (kind, type, params) ->
                val spec = PluginCatalog.find(kind, type)
                assertTrue("${macro.name}: unknown $kind $type", spec != null)
                assertTrue("${macro.name}: invalid $type $params", spec!!.isValid(params))
            }
        }
    }

    @Test
    fun `every template can be saved as it is`() {
        MacroTemplates.all.map { it.toMacro(text) }.forEach { macro ->
            assertTrue(macro.name.isNotBlank() && macro.triggers.isNotEmpty() && macro.actions.isNotEmpty())
        }
    }
}
