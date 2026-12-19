package id.gulamacro.data

import id.gulamacro.core.model.Macro
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class WorkspaceStoreTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val file: File get() = File(folder.root, "workspaces.json")

    private fun macro(id: String, workspace: String?) =
        Macro(id, id, triggers = emptyList(), actions = emptyList(), workspace = workspace)

    private fun Workspaces.activeIds(macros: List<Macro>) = active(macros).map { it.id }

    @Test
    fun `a new workspace opens, and changes are persisted`() {
        WorkspaceStore(file).apply {
            create("Ofice")
            val id = workspaces.value.open!!
            rename(id, "Office")
            setPaused(id, true)
        }

        val loaded = WorkspaceStore(file).workspaces.value
        val office = loaded.others.single()
        assertEquals(Workspace(office.id, "Office", paused = true), office)
        assertEquals(office.id, loaded.open)
    }

    @Test
    fun `pausing a workspace leaves the others running`() {
        val store = WorkspaceStore(file)
        store.create("Office")
        val office = store.workspaces.value.open
        val macros = listOf(macro("main", null), macro("office", office), macro("lost", "deleted-id"))

        store.setPaused(office, true)
        assertEquals(listOf("main", "lost"), store.workspaces.value.activeIds(macros))

        store.setPaused(null, true)
        store.setPaused(office, false)
        assertEquals(listOf("office"), store.workspaces.value.activeIds(macros))
    }

    @Test
    fun `the list shows the open workspace, and a search falls back to the others`() {
        val workspaces = Workspaces(listOf(Workspace("w1", "Office"), Workspace("w2", "Trips")), open = "w1")
        val main = macro("main", null)
        val office = macro("office", "w1")

        assertEquals(ListedMacros(listOf(office), elsewhere = false), workspaces.listed(listOf(main, office), searching = true))
        assertEquals(ListedMacros(listOf(main), elsewhere = true), workspaces.listed(listOf(main), searching = true))
        assertEquals(ListedMacros(emptyList(), elsewhere = false), workspaces.listed(listOf(main), searching = false))
        assertEquals(ListedMacros(emptyList(), elsewhere = false), workspaces.listed(emptyList(), searching = true))
        assertEquals(listOf(main), workspaces.copy(open = "deleted-id").listed(listOf(main, office), searching = false).macros)
    }

    @Test
    fun `a macro of an unknown workspace is in Main`() {
        assertNull(Workspaces().idOf(macro("a", "deleted-id")))
    }

    @Test
    fun `deleting opens Main`() {
        val store = WorkspaceStore(file)
        store.create("Office")
        store.delete(store.workspaces.value.open!!)

        assertEquals(Workspaces(), WorkspaceStore(file).workspaces.value)
    }

    @Test
    fun `an unreadable file is kept, and nothing that was paused starts`() {
        file.writeText("{broken")

        val loaded = WorkspaceStore(file).workspaces.value

        assertEquals(emptyList<String>(), loaded.activeIds(listOf(macro("a", "x"), macro("b", null))))
        assertTrue(File(folder.root, "workspaces.json.corrupt").exists())
    }
}
