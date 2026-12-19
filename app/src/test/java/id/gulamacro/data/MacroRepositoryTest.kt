package id.gulamacro.data

import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.model.Macro
import id.gulamacro.core.model.TriggerConfig
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class MacroRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val file: File get() = File(folder.root, "macros.json")

    private fun macro(id: String, name: String = id) =
        Macro(id, name, triggers = listOf(TriggerConfig("boot")), actions = listOf(ActionConfig("notify")))

    @Test
    fun `starts empty when no file exists`() {
        assertEquals(emptyList<Macro>(), MacroRepository(file).macros.value)
    }

    @Test
    fun `saved macros are persisted and reloaded`() {
        MacroRepository(file).apply {
            save(macro("a"))
            save(macro("b"))
        }

        assertEquals(listOf(macro("a"), macro("b")), MacroRepository(file).macros.value)
    }

    @Test
    fun `saving an existing id replaces it in place`() {
        val repository = MacroRepository(file)
        repository.save(macro("a"))
        repository.save(macro("b"))

        repository.save(macro("a", name = "renamed"))

        assertEquals(listOf(macro("a", name = "renamed"), macro("b")), repository.macros.value)
    }

    @Test
    fun `deleted macros are removed from disk`() {
        MacroRepository(file).apply {
            save(macro("a"))
            save(macro("b"))
            delete("a")
        }

        assertEquals(listOf(macro("b")), MacroRepository(file).macros.value)
    }

    @Test
    fun `a corrupt file loads empty and is backed up`() {
        file.writeText("{not json")

        val repository = MacroRepository(file)

        assertEquals(emptyList<Macro>(), repository.macros.value)
        assertEquals("{not json", File(folder.root, "macros.json.corrupt").readText())
    }

    @Test
    fun `unknown keys from newer versions are ignored`() {
        file.writeText(
            """[{"id":"a","name":"a","futureField":1,"triggers":[{"type":"boot"}],"actions":[{"type":"notify"}]}]""",
        )

        assertEquals(listOf(macro("a")), MacroRepository(file).macros.value)
    }

    @Test
    fun `no temporary file is left after saving`() {
        MacroRepository(file).save(macro("a"))

        assertFalse(File(folder.root, "macros.json.tmp").exists())
    }

    @Test
    fun `renaming a category changes all its macros and can merge two`() {
        MacroRepository(file).apply {
            addAll(listOf(macro("a").copy(category = "Sound"), macro("b").copy(category = "sound"), macro("c").copy(category = "Night"), macro("d")))
            renameCategory("Sound", "Night")
        }

        assertEquals(listOf("Night", "Night", "Night", null), MacroRepository(file).macros.value.map { it.category })
    }

    @Test
    fun `emptying a workspace turns its macros off only when asked`() {
        val repository = MacroRepository(file)
        val off = macro("b").copy(enabled = false)
        repository.addAll(listOf(macro("a").copy(workspace = "w1"), off.copy(workspace = "w1"), macro("c").copy(workspace = "w2")))

        repository.moveToMain("w1", turnOff = false)
        assertEquals(listOf(macro("a"), off, macro("c").copy(workspace = "w2")), repository.macros.value)

        repository.moveToMain("w2", turnOff = true)
        assertEquals(listOf(macro("a"), off, macro("c").copy(enabled = false)), repository.macros.value)
    }

    @Test
    fun `macros saved before categories existed still load`() {
        file.writeText("""[{"id":"a","name":"a","triggers":[{"type":"boot"}],"actions":[{"type":"notify"}]}]""")

        assertEquals(listOf(macro("a")), MacroRepository(file).macros.value)
    }

    @Test
    fun `addAll appends every macro in one write`() {
        MacroRepository(file).apply {
            save(macro("a"))
            addAll(listOf(macro("b"), macro("c")))
        }

        assertEquals(listOf(macro("a"), macro("b"), macro("c")), MacroRepository(file).macros.value)
    }
}
