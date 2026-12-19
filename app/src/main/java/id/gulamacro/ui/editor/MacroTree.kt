package id.gulamacro.ui.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.core.engine.StepOutcome
import id.gulamacro.core.model.ActionConfig
import id.gulamacro.ui.catalog.PluginCatalog
import id.gulamacro.ui.catalog.PluginKind
import id.gulamacro.ui.components.AccentCard
import id.gulamacro.ui.components.CardIcon
import id.gulamacro.ui.components.SectionHeader
import id.gulamacro.ui.components.configSummary

private const val FOLD_MILLIS = 200

/** What the tree leaves to the editor: how steps ended in the last run, which ones the user should look at, picking and configuring entries, and undoing a removal. */
class EntryActions(
    val outcomeOf: (Entry) -> StepOutcome?,
    val isUnchecked: (Entry) -> Boolean,
    val pick: (PluginKind, onDone: (Entry) -> Unit) -> Unit,
    val configure: (PluginKind, Entry, onDone: (Entry) -> Unit) -> Unit,
    val onRemoved: (undo: () -> Unit) -> Unit,
)

/** The whole macro as one connected flow, from what starts it to its last action. */
@Composable
fun MacroTree(draft: MacroDraft, actions: EntryActions) = Column(Modifier.rail(MaterialTheme.colorScheme.primary, startInset = 16.dp)) {
    PluginKind.entries.forEach { Section(it, draft.entries.getValue(it), actions) }
    Box(Modifier.railStop(MaterialTheme.colorScheme.primary).heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) {
        Text(stringResource(R.string.flow_end), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun Section(kind: PluginKind, entries: SnapshotStateList<Entry>, actions: EntryActions) {
    val (titleId, hint) = when (kind) {
        PluginKind.TRIGGER -> R.string.section_triggers to R.string.section_triggers_hint
        PluginKind.CONSTRAINT -> R.string.section_constraints to R.string.section_constraints_hint
        PluginKind.ACTION -> R.string.section_actions to R.string.section_actions_hint
    }
    val title = stringResource(titleId)
    SectionHeader(title, Modifier.railStop(MaterialTheme.colorScheme.primary)) {
        if (kind == PluginKind.ACTION) InsertFirst(title, entries, actions)
    }
    Text(
        text = stringResource(hint),
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(start = 28.dp, top = 8.dp, bottom = 12.dp),
    )
    EntryList(kind, entries, actions)
    if (entries.isEmpty()) Spacer(Modifier.height(16.dp))
}

/** Only actions run in order, so only they can be inserted between others. Entries added later unfold into place. */
@Composable
private fun EntryList(
    kind: PluginKind,
    entries: SnapshotStateList<Entry>,
    actions: EntryActions,
    modifier: Modifier = Modifier,
    branch: String? = null,
    onMoveOut: ((index: Int) -> Unit)? = null,
) {
    fun insertAt(index: Int) = actions.pick(kind) { entries.add(index, it) }
    val firstKeys = remember { entries.map { it.key }.toSet() }

    if (entries.isEmpty()) {
        EmptyStep(stringResource(kind.addLabel), Modifier.inBranch(branch)) { insertAt(0) }
        return
    }
    Column(modifier) {
        entries.forEachIndexed { index, entry ->
            key(entry.key) {
                val shown = remember { MutableTransitionState(entry.key in firstKeys).apply { targetState = true } }
                AnimatedVisibility(shown, enter = unfold) {
                    Column {
                        EntryCard(kind, entries, index, actions, branch, onMoveOut)
                        if (entry.type == ActionConfig.IF) Branches(entries, index, actions)
                        if (kind == PluginKind.ACTION || index == entries.lastIndex) {
                            InsertPoint(stringResource(R.string.add_after, summary(kind, entry))) { insertAt(index + 1) }
                        } else {
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }
            }
        }
    }
}

private val unfold = fadeIn(tween(FOLD_MILLIS)) + expandVertically(tween(FOLD_MILLIS))
private val fold = fadeOut(tween(FOLD_MILLIS)) + shrinkVertically(tween(FOLD_MILLIS))

@Composable
private fun Branches(entries: SnapshotStateList<Entry>, index: Int, actions: EntryActions) {
    val entry = entries[index]
    AnimatedVisibility(visible = !entry.collapsed, enter = unfold, exit = fold) {
        Column {
            Branch(stringResource(R.string.branch_yes), entry.then, actions, dashed = false) {
                entry.then.moveOut(it, entries, index)
            }
            Branch(stringResource(R.string.branch_no), entry.otherwise, actions, dashed = true) {
                entry.otherwise.moveOut(it, entries, index)
            }
        }
    }
}

private val PluginKind.addLabel: Int
    get() = when (this) {
        PluginKind.TRIGGER -> R.string.add_trigger
        PluginKind.CONSTRAINT -> R.string.add_constraint
        PluginKind.ACTION -> R.string.add_action
    }

@Composable
private fun EntryCard(
    kind: PluginKind,
    entries: SnapshotStateList<Entry>,
    index: Int,
    actions: EntryActions,
    branch: String?,
    onMoveOut: ((index: Int) -> Unit)?,
) {
    val entry = entries[index]
    val outcome = actions.outcomeOf(entry)
    val isIf = entry.type == ActionConfig.IF
    val onConditionChange: (Entry) -> Unit = { entries[index] = entry.copy(condition = it) }
    val pickCondition = { actions.pick(PluginKind.CONSTRAINT, onConditionChange) }
    AccentCard(
        accent = if (isIf) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
        contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 4.dp, bottom = 4.dp),
        modifier = Modifier.inBranch(branch),
        onClick = {
            when {
                !isIf -> actions.configure(kind, entry) { entries[index] = entry.copy(params = it.params) }
                entry.condition == null -> pickCondition()
                else -> actions.configure(PluginKind.CONSTRAINT, entry.condition, onConditionChange)
            }
        },
    ) {
        CardIcon(PluginCatalog.find(kind, entry.type))
        Column(Modifier.weight(1f)) {
            Text(summary(kind, entry), style = MaterialTheme.typography.bodyMedium)
            if (actions.isUnchecked(entry)) {
                Text(
                    text = stringResource(R.string.step_check),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            OutcomeText(outcome)
            if (entry.collapsed) {
                Text(
                    text = pluralStringResource(R.plurals.hidden_steps, entry.innerSteps, entry.innerSteps),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        if (outcome == StepOutcome.Done) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = stringResource(R.string.step_done),
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        if (isIf) FoldButton(entry.collapsed) { entries[index] = entry.copy(collapsed = !entry.collapsed) }
        EntryMenu(
            entries = entries,
            index = index,
            onChangeCondition = pickCondition.takeIf { isIf },
            onMoveOut = onMoveOut?.let { { it(index) } },
            onRemove = { actions.onRemoved(entries.removeWithUndo(index)) },
        )
    }
}

/** A finished step only gets a check mark, so that a run does not make every card taller. */
@Composable
private fun OutcomeText(outcome: StepOutcome?) {
    val (text, color) = when (outcome) {
        null, StepOutcome.Done -> return
        is StepOutcome.Branched -> {
            val branch = stringResource(if (outcome.conditionMet) R.string.branch_yes else R.string.branch_no)
            stringResource(R.string.step_branched, branch) to MaterialTheme.colorScheme.primary
        }
        is StepOutcome.Failed -> stringResource(R.string.step_failed, outcome.reason) to MaterialTheme.colorScheme.error
    }
    Text(text, color = color, style = MaterialTheme.typography.bodySmall)
}

/** Tells a screen reader which branch a step is in; others see it from the indentation. */
private fun Modifier.inBranch(branch: String?) = semantics { if (branch != null) stateDescription = branch }

@Composable
private fun FoldButton(collapsed: Boolean, onClick: () -> Unit) = IconButton(onClick) {
    Icon(
        imageVector = if (collapsed) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp,
        contentDescription = stringResource(if (collapsed) R.string.show_branches else R.string.hide_branches),
    )
}

@Composable
private fun summary(kind: PluginKind, entry: Entry): String = when {
    entry.type != ActionConfig.IF -> configSummary(kind, entry.type, entry.params)
    entry.condition == null -> stringResource(R.string.choose_condition)
    else -> stringResource(
        R.string.if_summary,
        configSummary(PluginKind.CONSTRAINT, entry.condition.type, entry.condition.params),
    )
}

@Composable
private fun Branch(
    title: String,
    entries: SnapshotStateList<Entry>,
    actions: EntryActions,
    dashed: Boolean,
    onMoveOut: (index: Int) -> Unit,
) {
    Column(Modifier.padding(start = BRANCH_INDENT)) {
        Row(
            modifier = Modifier.fillMaxWidth().branchLine(MaterialTheme.colorScheme.primary, dashed).heightIn(min = 48.dp).padding(start = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            InsertFirst(title, entries, actions)
        }
        EntryList(PluginKind.ACTION, entries, actions, Modifier.rail(MaterialTheme.colorScheme.primary, dashed = dashed), title, onMoveOut)
    }
}

/** Adds before the first action; an empty list already offers that in place of its cards. */
@Composable
private fun InsertFirst(title: String, entries: SnapshotStateList<Entry>, actions: EntryActions) {
    if (entries.isEmpty()) return
    IconButton(onClick = { actions.pick(PluginKind.ACTION) { entries.add(0, it) } }) {
        Icon(Icons.Filled.Add, stringResource(R.string.add_first, title), tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun EntryMenu(
    entries: SnapshotStateList<Entry>,
    index: Int,
    onChangeCondition: (() -> Unit)?,
    onMoveOut: (() -> Unit)?,
    onRemove: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    @Composable
    fun Item(label: Int, enabled: Boolean = true, onClick: () -> Unit) = DropdownMenuItem(
        text = { Text(stringResource(label)) },
        enabled = enabled,
        onClick = {
            expanded = false
            onClick()
        },
    )

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.MoreVert, stringResource(R.string.more_options))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Item(R.string.move_up, enabled = index > 0) { entries.move(index, index - 1) }
            Item(R.string.move_down, enabled = index < entries.lastIndex) { entries.move(index, index + 1) }
            if (entries.getOrNull(index - 1)?.type == ActionConfig.IF) {
                Item(R.string.move_into_yes) { entries.moveIntoBranchAbove(index, Entry::then) }
                Item(R.string.move_into_no) { entries.moveIntoBranchAbove(index, Entry::otherwise) }
            }
            if (onMoveOut != null) Item(R.string.move_out, onClick = onMoveOut)
            Item(R.string.duplicate) { entries.duplicate(index) }
            if (onChangeCondition != null) Item(R.string.change_condition, onClick = onChangeCondition)
            Item(R.string.remove, onClick = onRemove)
        }
    }
}
