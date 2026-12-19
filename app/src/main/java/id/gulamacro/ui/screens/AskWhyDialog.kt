package id.gulamacro.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.core.model.Macro
import id.gulamacro.data.AssistantState
import id.gulamacro.data.LogEntry
import id.gulamacro.data.MacroText
import id.gulamacro.data.whyPrompt
import id.gulamacro.ui.catalog.PrivateValues
import id.gulamacro.ui.catalog.runText
import id.gulamacro.ui.editor.NewAssistant

/** Asks an AI why [macro] failed in [entry]: the connected one, or without [hasAi] a chat app, which shows the answer itself. */
@Composable
internal fun AskWhyDialog(macro: Macro, entry: LogEntry, hasAi: Boolean, newAssistant: NewAssistant, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val assistant = remember { newAssistant(scope) { answer -> "it was empty".takeIf { answer.isBlank() } } }
    val state by assistant.state.collectAsState()

    fun prompt(): String {
        val private = PrivateValues(macro)
        return whyPrompt(MacroText.write(private.masked), runText(entry, private), languageOf(resources))
    }

    fun useChatApp() {
        sharePrompt(context, prompt())
        onDismiss()
    }

    AlertDialog(
        // A stray tap must not throw away an answer that may already be paid for.
        onDismissRequest = { if (state == AssistantState.Idle) onDismiss() },
        title = { Text(stringResource(R.string.ask_why)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (val current = state) {
                    AssistantState.Idle -> Text(stringResource(R.string.ask_why_notice), style = MaterialTheme.typography.bodyMedium)
                    AssistantState.Working -> Text(stringResource(R.string.ask_why_working), style = MaterialTheme.typography.bodyMedium)
                    is AssistantState.Failed -> {
                        Text(stringResource(current.failure.message), style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = ::useChatApp) { Text(stringResource(R.string.assistant_use_chat_app)) }
                    }
                    is AssistantState.Done -> SelectionContainer {
                        Text(current.answer.trim(), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            if (state == AssistantState.Idle) {
                TextButton(onClick = { if (hasAi) assistant.ask(prompt()) else useChatApp() }) { Text(stringResource(R.string.ask)) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(if (state is AssistantState.Done) R.string.close else R.string.cancel))
            }
        },
    )
}
