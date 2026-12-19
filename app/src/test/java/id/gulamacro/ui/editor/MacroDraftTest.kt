package id.gulamacro.ui.editor

import id.gulamacro.core.engine.LastRun
import id.gulamacro.core.engine.StepOutcome
import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.model.ConstraintConfig
import id.gulamacro.core.model.Macro
import id.gulamacro.core.model.duplicate
import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.ui.catalog.PluginKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MacroDraftTest {

    private val message = ActionConfig("notify", mapOf("title" to "Hi"))
    private val webRequest = ActionConfig("http_request", mapOf("method" to "GET", "url" to "https://example.com"))
    private val openApp = ActionConfig("launch_app", mapOf("package" to "com.example.app"))
    private val fromOutside = Macro(
        "", "Web", triggers = listOf(TriggerConfig("boot")),
        actions = listOf(message, ActionConfig(ActionConfig.IF, condition = ConstraintConfig("charging_state"), then = listOf(webRequest))),
    )

    private fun MacroDraft.actions() = entries.getValue(PluginKind.ACTION)

    @Test
    fun `steps from outside that touch the user's own things ask for a look`() {
        val draft = MacroDraft(null).apply { fill(fromOutside) }
        val request = draft.actions()[1].then.single()

        assertEquals(1, draft.uncheckedCount)
        assertTrue(draft.isUnchecked(request))
        assertEquals(1, MacroDraft.restore(draft.saveState()).uncheckedCount)
        assertTrue(MacroDraft.restore(draft.saveState()).let { it.isUnchecked(it.actions()[1].then.single()) })

        draft.markChecked(request)

        assertEquals(0, draft.uncheckedCount)
    }

    @Test
    fun `a removed step no longer asks for a look`() {
        val draft = MacroDraft(null).apply { fill(fromOutside) }

        draft.actions().removeAt(1)

        assertEquals(0, draft.uncheckedCount)
    }

    @Test
    fun `the user's own macros do not ask for a look`() = assertEquals(0, MacroDraft(fromOutside).uncheckedCount)

    @Test
    fun `a change only asks for a look at what is new, and can be undone`() {
        val before = fromOutside.copy(id = "m1", category = "Sound", tags = listOf("home"), workspace = "office", enabled = false)
        val draft = MacroDraft(before)

        val undo = draft.replaceWith(fromOutside.copy(name = "New", actions = fromOutside.actions + openApp))

        assertEquals(before.copy(name = "New", actions = before.actions + openApp), draft.toMacro())
        assertEquals(1, draft.uncheckedCount)
        assertTrue(draft.isUnchecked(draft.actions().last()))

        undo()

        assertEquals(before, draft.toMacro())
        assertEquals(0, draft.uncheckedCount)
    }

    @Test
    fun `a change does not hide steps that still need a look`() {
        val draft = MacroDraft(null).apply { fill(fromOutside) }

        draft.replaceWith(fromOutside.copy(name = "New"))

        assertEquals(1, draft.uncheckedCount)
    }

    @Test
    fun `an unchanged draft saves the same macro`() {
        val macro = Macro(
            id = "m1",
            name = "Night",
            enabled = false,
            triggers = listOf(TriggerConfig("charging", mapOf("state" to "connected"))),
            constraints = listOf(ConstraintConfig("time_range", mapOf("from" to "22:00", "to" to "06:00"))),
            actions = listOf(ActionConfig("ringer_mode", mapOf("mode" to "silent"))),
        )

        assertEquals(macro, MacroDraft(macro).toMacro())
    }

    @Test
    fun `the category is an edit that saving, copying and restoring keep`() {
        val draft = MacroDraft(Macro("m1", "Night", triggers = emptyList(), actions = emptyList(), category = "Sound"))
        assertEquals("Sound", draft.toMacro().category)
        assertFalse(draft.isChanged)

        draft.category = "Evening"

        assertTrue(draft.isChanged)
        assertEquals("Evening", draft.toMacro().category)
        assertEquals("Evening", draft.toMacro().duplicate("Copy").category)
        assertEquals("Evening", MacroDraft.restore(draft.saveState()).category)
    }

    @Test
    fun `tags are an edit that saving, copying and restoring keep`() {
        val draft = MacroDraft(Macro("m1", "Night", triggers = emptyList(), actions = emptyList(), tags = listOf("home")))
        assertFalse(draft.isChanged)

        draft.tags += "night"

        val expected = listOf("home", "night")
        assertTrue(draft.isChanged)
        assertEquals(expected, draft.toMacro().tags)
        assertEquals(expected, draft.toMacro().duplicate("Copy").tags)
        assertEquals(expected, MacroDraft.restore(draft.saveState()).tags)
    }

    @Test
    fun `pasting adds tags to the chosen ones without doubles`() {
        val draft = MacroDraft(null).apply { tags = listOf("home") }

        draft.fill(Macro("", "Night", triggers = emptyList(), actions = emptyList(), tags = listOf("Home", "night")))

        assertEquals(listOf("home", "night"), draft.tags)
    }

    @Test
    fun `a new macro belongs to the open workspace, an existing one keeps its own`() {
        val existing = Macro("m1", "Night", triggers = emptyList(), actions = emptyList(), workspace = "office")

        val new = MacroDraft(null, newIn = "home")
        assertFalse(new.isChanged)
        assertEquals("home", new.toMacro().workspace)
        assertEquals("home", MacroDraft.copyOf(existing, "home").toMacro().workspace)
        new.fill(existing)
        assertEquals("home", new.toMacro().workspace)

        val draft = MacroDraft(existing, newIn = "home")
        assertEquals("office", draft.toMacro().workspace)
        draft.workspace = null
        assertTrue(draft.isChanged)
        assertNull(MacroDraft.restore(draft.saveState()).workspace)
    }

    @Test
    fun `pasting keeps a chosen category unless the text has its own`() {
        val pasted = Macro("", "Night", triggers = emptyList(), actions = emptyList())
        val draft = MacroDraft(null).apply { category = "Sound" }

        draft.fill(pasted)
        assertEquals("Sound", draft.category)

        draft.fill(pasted.copy(category = "Evening"))
        assertEquals("Evening", draft.category)
    }

    @Test
    fun `a new draft is enabled and says which part is missing`() {
        val draft = MacroDraft(null)
        assertTrue(draft.isNew)
        assertEquals(MissingPart.TRIGGER, draft.missing)

        draft.entries.getValue(PluginKind.TRIGGER).add(Entry("boot", emptyMap()))
        assertEquals(MissingPart.ACTION, draft.missing)

        draft.entries.getValue(PluginKind.ACTION).add(Entry("play_sound", emptyMap()))
        assertNull(draft.missing)

        assertTrue(draft.toMacro().enabled)
    }

    @Test
    fun `the suggested name is only used when none is typed`() {
        val draft = MacroDraft(null)
        draft.name = "  "
        assertEquals("Time → Vibrate", draft.toMacro("Time → Vibrate").name)

        draft.name = "  Morning  "
        assertEquals("Morning", draft.toMacro("Time → Vibrate").name)
    }

    @Test
    fun `a restored draft keeps unsaved edits, its id and whether it is new`() {
        val draft = MacroDraft(null)
        draft.name = "Half typed "
        draft.entries.getValue(PluginKind.ACTION).add(Entry("vibrate", mapOf("millis" to "300")))

        val restored = MacroDraft.restore(draft.saveState())

        assertEquals(draft.id, restored.id)
        assertTrue(restored.isNew)
        assertEquals("Half typed ", restored.name)
        assertEquals(draft.toMacro(), restored.toMacro())
    }

    @Test
    fun `a copy is a new draft with its own id and the same content`() {
        val template = Macro("", "Silent at night", triggers = listOf(TriggerConfig("boot")), actions = emptyList())

        val draft = MacroDraft.copyOf(template)

        assertTrue(draft.isNew)
        assertTrue(draft.id.isNotBlank())
        assertEquals(template.copy(id = draft.id), draft.toMacro())
    }

    private val withIf = Macro(
        id = "m1",
        name = "Counter",
        triggers = listOf(TriggerConfig("battery_level", mapOf("op" to "below", "percent" to "20"))),
        actions = listOf(
            ActionConfig(
                type = ActionConfig.IF,
                condition = ConstraintConfig("variable", mapOf("name" to "count", "op" to "less", "value" to "3")),
                then = listOf(
                    ActionConfig("increment_variable", mapOf("name" to "count", "by" to "1")),
                    ActionConfig(ActionConfig.IF, condition = ConstraintConfig("day_of_week"), then = listOf(ActionConfig("play_sound"))),
                ),
                otherwise = listOf(ActionConfig("set_variable", mapOf("name" to "done", "value" to "yes"))),
            ),
        ),
    )

    @Test
    fun `nested if blocks survive editing and restoring`() {
        val draft = MacroDraft(withIf)

        assertEquals(withIf, draft.toMacro())
        assertEquals(withIf, MacroDraft.restore(draft.saveState()).toMacro())
    }

    @Test
    fun `moving an action changes the order it runs in`() {
        val draft = MacroDraft(null)
        val actions = draft.entries.getValue(PluginKind.ACTION)
        listOf("notify", "vibrate", "delay").forEach { actions.add(Entry(it, emptyMap())) }

        actions.move(2, 1)
        assertEquals(listOf("notify", "delay", "vibrate"), draft.toMacro().actions.map { it.type })

        actions.move(0, 1)
        assertEquals(listOf("delay", "notify", "vibrate"), draft.toMacro().actions.map { it.type })
    }

    @Test
    fun `an if block moves together with its branches`() {
        val draft = MacroDraft(withIf)
        val actions = draft.entries.getValue(PluginKind.ACTION)
        actions.add(Entry("vibrate", mapOf("millis" to "300")))
        actions.move(0, 1)

        assertEquals(withIf.actions.single(), draft.toMacro().actions.last())
    }

    @Test
    fun `a pasted macro fills an empty draft and keeps the draft's id`() {
        val draft = MacroDraft(null)
        draft.fill(withIf)

        assertEquals(withIf.copy(id = draft.id), draft.toMacro())
    }

    @Test
    fun `adding to a branch changes the saved macro`() {
        val draft = MacroDraft(withIf)
        draft.entries.getValue(PluginKind.ACTION).single().otherwise.add(Entry("vibrate", mapOf("millis" to "300")))

        assertEquals(listOf("set_variable", "vibrate"), draft.toMacro().actions.single().otherwise.map { it.type })
    }

    @Test
    fun `actions inserted first, between others and inside a branch are saved in that order`() {
        val draft = MacroDraft(withIf)
        val actions = draft.entries.getValue(PluginKind.ACTION)
        actions.add(0, Entry("notify", emptyMap()))
        actions.add(2, Entry("delay", emptyMap()))
        actions[1].then.add(1, Entry("vibrate", emptyMap()))

        val saved = MacroDraft.restore(draft.saveState()).toMacro().actions

        assertEquals(listOf("notify", "if", "delay"), saved.map { it.type })
        assertEquals(listOf("increment_variable", "vibrate", "if"), saved[1].then.map { it.type })
    }

    private fun types(entries: List<Entry>) = entries.map { it.type }

    @Test
    fun `folding an if block counts every step inside and is not a change`() {
        val draft = MacroDraft(withIf)
        val actions = draft.entries.getValue(PluginKind.ACTION)

        assertEquals(4, actions.single().innerSteps)

        actions[0] = actions[0].copy(collapsed = true)
        assertFalse(draft.isChanged)
        assertEquals(withIf, draft.toMacro())
    }

    @Test
    fun `editing a duplicated if block leaves the original alone`() {
        val draft = MacroDraft(withIf)
        val actions = draft.entries.getValue(PluginKind.ACTION)
        actions.duplicate(0)
        assertEquals(listOf(withIf.actions.single(), withIf.actions.single()), draft.toMacro().actions)

        actions[1].then.clear()
        actions[0].then[1].then.add(Entry("vibrate", emptyMap()))

        val (original, copy) = draft.toMacro().actions
        assertEquals(listOf("play_sound", "vibrate"), original.then[1].then.map { it.type })
        assertTrue(copy.then.isEmpty())
    }

    @Test
    fun `an action moves to the end of a branch of the if block above it`() {
        val actions = MacroDraft(withIf).entries.getValue(PluginKind.ACTION)
        actions[0] = actions[0].copy(collapsed = true)
        actions += listOf(Entry("vibrate", emptyMap()), Entry("delay", emptyMap()), Entry("notify", emptyMap()))

        actions.moveIntoBranchAbove(1, Entry::then)
        actions.moveIntoBranchAbove(1, Entry::otherwise)

        assertEquals(listOf("if", "notify"), types(actions))
        assertEquals(listOf("increment_variable", "if", "vibrate"), types(actions[0].then))
        assertEquals(listOf("set_variable", "delay"), types(actions[0].otherwise))
        assertFalse(actions[0].collapsed)
    }

    @Test
    fun `an action moves out to the place right after its if block`() {
        val actions = MacroDraft(withIf).entries.getValue(PluginKind.ACTION)
        actions.add(Entry("notify", emptyMap()))
        val branch = actions[0].then

        branch.moveOut(0, actions, ifIndex = 0)
        assertEquals(listOf("if", "increment_variable", "notify"), types(actions))

        branch.moveOut(0, actions, ifIndex = 0)
        assertEquals(listOf("if", "if", "increment_variable", "notify"), types(actions))
        assertTrue(branch.isEmpty())
    }

    @Test
    fun `undoing a removal puts the step back with its branches`() {
        val draft = MacroDraft(withIf)
        val actions = draft.entries.getValue(PluginKind.ACTION)
        actions.add(Entry("vibrate", emptyMap()))
        val before = draft.toMacro()

        val undo = actions.removeWithUndo(0)
        assertEquals(listOf("vibrate"), types(actions))

        undo()
        assertEquals(before, draft.toMacro())
    }

    @Test
    fun `undo still works when the list got shorter in the meantime`() {
        val actions = MacroDraft(withIf).entries.getValue(PluginKind.ACTION)
        actions.add(Entry("vibrate", emptyMap()))

        val undo = actions.removeWithUndo(1)
        actions.clear()
        undo()

        assertEquals(listOf("vibrate"), types(actions))
    }

    @Test
    fun `a moved step keeps its key and a duplicate gets its own`() {
        val actions = MacroDraft(withIf).entries.getValue(PluginKind.ACTION)
        val key = actions[0].key
        actions.duplicate(0)
        actions.move(0, 1)

        assertEquals(key, actions[1].key)
        assertNotEquals(key, actions[0].key)
    }

    @Test
    fun `suggests variables set inside branches and the trigger's data`() {
        val draft = MacroDraft(withIf)

        assertEquals(setOf("count", "done"), draft.variableNames)
        assertEquals(listOf("trigger.percent"), draft.triggerValues)
    }

    @Test
    fun `knows whether closing would lose an edit`() {
        val draft = MacroDraft(withIf)
        assertFalse(draft.isChanged)
        assertFalse(MacroDraft(null).isChanged)

        draft.entries.getValue(PluginKind.ACTION).single().otherwise.add(Entry("play_sound", emptyMap()))
        assertTrue(draft.isChanged)
        assertTrue(MacroDraft.restore(draft.saveState()).isChanged)

        draft.entries.getValue(PluginKind.ACTION).single().otherwise.removeAt(draft.entries.getValue(PluginKind.ACTION).single().otherwise.lastIndex)
        assertFalse(draft.isChanged)
    }

    @Test
    fun `a copy holds the edits but is a different, disabled macro`() {
        val draft = MacroDraft(withIf)
        draft.entries.getValue(PluginKind.ACTION).add(Entry("play_sound", emptyMap()))

        val copy = draft.toMacro().duplicate("Other")

        assertNotEquals(withIf.id, copy.id)
        assertEquals(draft.toMacro().copy(id = copy.id, name = "Other", enabled = false), copy)
    }

    @Test
    fun `offers the variable a web answer is saved in`() {
        val request = ActionConfig("http_request", mapOf("method" to "GET", "url" to "https://example.com", "save_to" to "lamp"))
        val macro = Macro("m1", "Lamp", triggers = emptyList(), actions = listOf(request, request.copy(params = request.params - "save_to")))

        assertEquals(setOf("lamp"), MacroDraft(macro).variableNames)
    }

    @Test
    fun `offers every value of the phone status`() {
        val macro = Macro("m1", "Status", triggers = emptyList(), actions = listOf(ActionConfig("read_status", mapOf("name" to "hp"))))

        assertEquals(
            setOf("hp", "hp_ram", "hp_storage", "hp_battery", "hp_temperature", "hp_heat"),
            MacroDraft(macro).variableNames,
        )
    }

    @Test
    fun `a restored draft of an existing macro is not new`() {
        val macro = Macro("m1", "Night", triggers = emptyList(), actions = emptyList())

        assertFalse(MacroDraft.restore(MacroDraft(macro).saveState()).isNew)
    }

    @Test
    fun `outcomes of a run belong to the steps of the chosen branch`() {
        val block = ActionConfig(
            ActionConfig.IF,
            condition = ConstraintConfig("day_of_week"),
            then = listOf(ActionConfig("play_sound")),
            otherwise = listOf(ActionConfig("play_sound")),
        )
        val macro = Macro("m", "m", triggers = emptyList(), actions = listOf(block, ActionConfig("vibrate"), ActionConfig("vibrate")))
        val draft = MacroDraft(macro)
        val steps = draft.entries.getValue(PluginKind.ACTION)
        val branched = StepOutcome.Branched(conditionMet = false)
        val failed = StepOutcome.Failed("boom")
        val run = LastRun(macro.actions, listOf(branched, StepOutcome.Done, failed))

        assertEquals(
            mapOf(steps[0].key to branched, steps[0].otherwise[0].key to StepOutcome.Done, steps[1].key to failed),
            draft.outcomesOf(run),
        )

        steps.removeAt(2)
        assertEquals(emptyMap<Any, StepOutcome>(), draft.outcomesOf(run))
    }
}
