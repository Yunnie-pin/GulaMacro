package id.gulamacro.data

import id.gulamacro.core.model.Macro
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class QuickRunStoreTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val file: File get() = File(folder.root, "quick-run.json")
    private val macros = listOf("a", "b", "c", "d", "e").map { Macro(it, it, triggers = emptyList(), actions = emptyList()) }

    @Test
    fun `assignments are persisted and reloaded`() {
        QuickRunStore(file).apply {
            setTile(0, "a")
            setTile(2, "b")
            setShortcut("c", enabled = true, macros)
        }

        assertEquals(QuickRun(mapOf(0 to "a", 2 to "b"), listOf("c")), QuickRunStore(file).quickRun.value)
    }

    @Test
    fun `a tile can be cleared`() {
        val store = QuickRunStore(file)
        store.setTile(1, "a")
        store.setTile(1, null)

        assertEquals(QuickRun(), store.quickRun.value)
    }

    @Test
    fun `shortcuts stop at the limit and can be removed`() {
        val store = QuickRunStore(file)
        macros.forEach { store.setShortcut(it.id, enabled = true, macros) }
        assertEquals(listOf("a", "b", "c", "d"), store.quickRun.value.shortcuts)

        store.setShortcut("b", enabled = false, macros)
        assertEquals(listOf("a", "c", "d"), store.quickRun.value.shortcuts)
    }

    @Test
    fun `deleted macros do not use up the shortcut limit`() {
        val store = QuickRunStore(file)
        listOf("a", "b", "c", "d").forEach { store.setShortcut(it, enabled = true, macros) }

        store.setShortcut("e", enabled = true, macros.filter { it.id != "a" })

        assertEquals(listOf("b", "c", "d", "e"), store.quickRun.value.shortcuts)
    }

    @Test
    fun `deleted macros are not offered for running`() {
        val quickRun = QuickRun(mapOf(0 to "gone", 1 to "a"), listOf("gone", "b"))

        assertNull(quickRun.tileMacro(0, macros))
        assertEquals("a", quickRun.tileMacro(1, macros)?.id)
        assertEquals(listOf("b"), quickRun.shortcutMacros(macros).map { it.id })
    }

    @Test
    fun `an unreadable file starts over`() {
        file.writeText("{broken")

        assertEquals(QuickRun(), QuickRunStore(file).quickRun.value)
    }
}
