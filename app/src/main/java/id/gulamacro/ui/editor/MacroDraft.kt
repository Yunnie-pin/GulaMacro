package id.gulamacro.ui.editor

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import id.gulamacro.R
import id.gulamacro.core.engine.LastRun
import id.gulamacro.core.engine.StepOutcome
import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.model.ConstraintConfig
import id.gulamacro.core.model.Macro
import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.core.model.categoryName
import id.gulamacro.core.model.flattened
import id.gulamacro.plugins.actions.ReadStatusAction
import id.gulamacro.core.model.hasTag
import id.gulamacro.core.model.tagNames
import id.gulamacro.ui.catalog.PluginCatalog
import id.gulamacro.ui.catalog.PluginKind
import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

enum class MissingPart(@StringRes val hint: Int) {
    TRIGGER(R.string.missing_trigger),
    ACTION(R.string.missing_action),
}

/** [condition], [then], [otherwise] and [collapsed] are only used by "if" entries. */
data class Entry(
    val type: String,
    val params: Map<String, String>,
    val condition: Entry? = null,
    val then: SnapshotStateList<Entry> = mutableStateListOf(),
    val otherwise: SnapshotStateList<Entry> = mutableStateListOf(),
    val collapsed: Boolean = false,
    /** Stays the same while the entry is edited or moved, so the tree can tell new entries from old ones. */
    val key: Any = Any(),
) {
    /** Steps inside the branches, at any depth. */
    val innerSteps: Int
        get() = (then + otherwise).sumOf { 1 + it.innerSteps }
}

/** Editable copy of a macro; nothing is stored until [toMacro] is saved. */
class MacroDraft private constructor(
    existing: Macro?,
    val isNew: Boolean,
    original: Macro? = null,
    workspace: String? = existing?.workspace,
) {
    /** Without an [existing] macro, the draft is a new one for the workspace [newIn]. */
    constructor(existing: Macro?, newIn: String? = null) :
        this(existing, isNew = existing == null, workspace = if (existing == null) newIn else existing.workspace)

    val id: String = existing?.id ?: UUID.randomUUID().toString()
    private val enabled = existing?.enabled ?: true

    var name by mutableStateOf(existing?.name.orEmpty())
    var category by mutableStateOf(existing?.categoryName)
    var tags by mutableStateOf(existing?.tagNames.orEmpty())
    var workspace by mutableStateOf(workspace)

    val entries: Map<PluginKind, SnapshotStateList<Entry>> = mapOf(
        PluginKind.TRIGGER to stateListOf(existing?.triggers.orEmpty().map { it.toEntry() }),
        PluginKind.CONSTRAINT to stateListOf(existing?.constraints.orEmpty().map { it.toEntry() }),
        PluginKind.ACTION to stateListOf(existing?.actions.orEmpty().map { it.toEntry() }),
    )

    /** Keys of entries that came from outside, such as an AI, and that the user has not looked at yet. */
    private var unchecked by mutableStateOf(emptySet<Any>())

    private val original = original ?: snapshot(name)

    /** Whether closing the editor would lose something. */
    val isChanged: Boolean
        get() = snapshot(name) != original

    /** Triggers, then actions with their branches: always in the same order for the same macro. */
    private val steps: List<Pair<PluginKind, Entry>>
        get() = entries.getValue(PluginKind.TRIGGER).map { PluginKind.TRIGGER to it } +
            entries.getValue(PluginKind.ACTION).withBranches().map { PluginKind.ACTION to it }

    val uncheckedCount: Int
        get() = steps.count { (_, entry) -> isUnchecked(entry) }

    fun isUnchecked(entry: Entry) = entry.key in unchecked

    fun markChecked(entry: Entry) {
        unchecked = unchecked - entry.key
    }

    /** Asks for a look at every entry worth it, apart from the [known] ones. */
    private fun askToCheck(known: Set<StepContent>) {
        unchecked = steps
            .filter { (kind, entry) -> PluginCatalog.isWorthChecking(kind, entry.type, entry.params) && contentOf(kind, entry) !in known }
            .map { (_, entry) -> entry.key }
            .toSet()
    }

    /** Takes over what [macro] does. Category, tags and workspace stay. Returns how to undo it. */
    fun replaceWith(macro: Macro): () -> Unit {
        val oldName = name
        val oldUnchecked = unchecked
        val oldEntries = entries.mapValues { (_, list) -> list.toList() }
        val known = steps.filterNot { (_, entry) -> isUnchecked(entry) }.map { (kind, entry) -> contentOf(kind, entry) }.toSet()

        name = macro.name
        replaceEntries(
            mapOf(
                PluginKind.TRIGGER to macro.triggers.map { it.toEntry() },
                PluginKind.CONSTRAINT to macro.constraints.map { it.toEntry() },
                PluginKind.ACTION to macro.actions.map { it.toEntry() },
            ),
        )
        askToCheck(known)
        return {
            name = oldName
            replaceEntries(oldEntries)
            unchecked = oldUnchecked
        }
    }

    private fun replaceEntries(new: Map<PluginKind, List<Entry>>) = entries.forEach { (kind, list) ->
        list.clear()
        list += new.getValue(kind)
    }

    /** Adds the contents of [macro], for pasting into an empty draft. */
    fun fill(macro: Macro) {
        name = macro.name
        category = macro.categoryName ?: category
        tags = tags + macro.tagNames.filterNot(tags::hasTag)
        entries.getValue(PluginKind.TRIGGER) += macro.triggers.map { it.toEntry() }
        entries.getValue(PluginKind.CONSTRAINT) += macro.constraints.map { it.toEntry() }
        entries.getValue(PluginKind.ACTION) += macro.actions.map { it.toEntry() }
        askToCheck(known = emptySet())
    }

    /** The first thing that still keeps this macro from being saved, or null when it is complete. */
    val missing: MissingPart?
        get() = when {
            entries.getValue(PluginKind.TRIGGER).isEmpty() -> MissingPart.TRIGGER
            entries.getValue(PluginKind.ACTION).isEmpty() -> MissingPart.ACTION
            else -> null
        }

    /** Variables this macro writes, including ones no run has created yet. */
    val variableNames: Set<String>
        get() = entries.getValue(PluginKind.ACTION).map { it.toAction() }.flattened()
            .flatMap { action ->
                val name = VARIABLE_PARAMS[action.type]?.let { action.params[it] }
                if (name != null && action.type == "read_status") ReadStatusAction.variableNames(name) else listOfNotNull(name)
            }
            .toSet()

    /** Names such as "trigger.percent" that this macro's triggers provide. */
    val triggerValues: List<String>
        get() = entries.getValue(PluginKind.TRIGGER)
            .flatMap { PluginCatalog.find(PluginKind.TRIGGER, it.type)?.data.orEmpty() }
            .distinct()
            .map { "trigger.$it" }

    /** How each step of [run] ended, by entry key. Empty once the actions differ from the ones that ran. */
    fun outcomesOf(run: LastRun): Map<Any, StepOutcome> {
        val actions = entries.getValue(PluginKind.ACTION)
        if (actions.map { it.toAction() } != run.actions) return emptyMap()
        return buildMap { putOutcomes(actions, run.outcomes.iterator()) }
    }

    private fun MutableMap<Any, StepOutcome>.putOutcomes(steps: List<Entry>, outcomes: Iterator<StepOutcome>) {
        for (step in steps) {
            if (!outcomes.hasNext()) return
            val outcome = outcomes.next()
            put(step.key, outcome)
            if (outcome is StepOutcome.Branched) putOutcomes(if (outcome.conditionMet) step.then else step.otherwise, outcomes)
        }
    }

    /** Without a typed name the macro gets the [suggestedName]. */
    fun toMacro(suggestedName: String = "") = snapshot(name.trim().ifEmpty { suggestedName })

    /** The draft exactly as typed, for surviving rotation and process death. */
    fun saveState(): String {
        val positions = steps.mapIndexedNotNull { index, (_, entry) -> index.takeIf { isUnchecked(entry) } }
        return Json.encodeToString(SavedDraft.serializer(), SavedDraft(snapshot(name), isNew, original, positions))
    }

    private fun snapshot(name: String) = Macro(
        id = id,
        name = name,
        enabled = enabled,
        triggers = entries.getValue(PluginKind.TRIGGER).map { TriggerConfig(it.type, it.params) },
        constraints = entries.getValue(PluginKind.CONSTRAINT).map { ConstraintConfig(it.type, it.params) },
        actions = entries.getValue(PluginKind.ACTION).map { it.toAction() },
        category = category,
        tags = tags,
        workspace = workspace,
    )

    companion object {
        /** The param that names the variable, for each action that writes one. */
        private val VARIABLE_PARAMS = mapOf(
            "set_variable" to "name",
            "increment_variable" to "name",
            "read_status" to "name",
            "http_request" to "save_to",
        )

        /** A new draft for [workspace], prefilled from [macro], such as a template. */
        fun copyOf(macro: Macro, workspace: String? = null) =
            MacroDraft(macro.copy(id = UUID.randomUUID().toString(), workspace = workspace), isNew = true)

        fun restore(state: String): MacroDraft {
            val saved = Json.decodeFromString(SavedDraft.serializer(), state)
            return MacroDraft(saved.macro, saved.isNew, saved.original).apply {
                unchecked = steps.filterIndexed { index, _ -> index in saved.unchecked }.map { (_, entry) -> entry.key }.toSet()
            }
        }

        val Saver = Saver<MacroDraft, String>(save = { it.saveState() }, restore = ::restore)
    }
}

fun MutableList<Entry>.move(from: Int, to: Int) = add(to, removeAt(from))

fun MutableList<Entry>.duplicate(index: Int) = add(index + 1, this[index].deepCopy())

/** Moves an entry to the end of a branch of the "if" right above it, and unfolds that "if" so the entry stays visible. */
fun MutableList<Entry>.moveIntoBranchAbove(index: Int, branch: (Entry) -> MutableList<Entry>) {
    branch(this[index - 1]).add(removeAt(index))
    this[index - 1] = this[index - 1].copy(collapsed = false)
}

/** Moves an entry out of a branch, to the place right after the "if" at [ifIndex] in [outer]. */
fun MutableList<Entry>.moveOut(index: Int, outer: MutableList<Entry>, ifIndex: Int) = outer.add(ifIndex + 1, removeAt(index))

/** Returns how to put the entry back in its place. */
fun MutableList<Entry>.removeWithUndo(index: Int): () -> Unit {
    val entry = removeAt(index)
    return { add(index.coerceAtMost(size), entry) }
}

/** Branches are mutable, so a plain copy would share them with the original. */
private fun Entry.deepCopy(): Entry = copy(
    key = Any(),
    then = stateListOf(then.map { it.deepCopy() }),
    otherwise = stateListOf(otherwise.map { it.deepCopy() }),
)

private data class StepContent(val kind: PluginKind, val type: String, val params: Map<String, String>)

private fun contentOf(kind: PluginKind, entry: Entry) = StepContent(kind, entry.type, entry.params)

private fun List<Entry>.withBranches(): List<Entry> = flatMap { listOf(it) + it.then.withBranches() + it.otherwise.withBranches() }

private fun stateListOf(items: List<Entry>) = mutableStateListOf<Entry>().apply { addAll(items) }

private fun TriggerConfig.toEntry() = Entry(type, params)

private fun ConstraintConfig.toEntry() = Entry(type, params)

private fun ActionConfig.toEntry(): Entry = Entry(
    type = type,
    params = params,
    condition = condition?.toEntry(),
    then = stateListOf(then.map { it.toEntry() }),
    otherwise = stateListOf(otherwise.map { it.toEntry() }),
)

private fun Entry.toAction(): ActionConfig = ActionConfig(
    type = type,
    params = params,
    condition = condition?.let { ConstraintConfig(it.type, it.params) },
    then = then.map { it.toAction() },
    otherwise = otherwise.map { it.toAction() },
)

@Serializable
private class SavedDraft(val macro: Macro, val isNew: Boolean, val original: Macro, val unchecked: List<Int>)
