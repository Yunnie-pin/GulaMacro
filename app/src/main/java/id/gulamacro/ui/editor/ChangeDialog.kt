package id.gulamacro.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.core.model.Macro
import id.gulamacro.data.AssistantState
import id.gulamacro.data.MacroAssistant
import id.gulamacro.data.MacroText
import id.gulamacro.ui.catalog.PrivateValues
import id.gulamacro.ui.catalog.problemInAnswer
import id.gulamacro.ui.components.GulaTextField
import id.gulamacro.ui.screens.languageOf
import id.gulamacro.ui.screens.macroPrompt
import id.gulamacro.ui.screens.message
import id.gulamacro.ui.screens.sharePrompt
import kotlinx.coroutines.CoroutineScope

/** Builds an assistant that judges answers with the given check. */
typealias NewAssistant = (CoroutineScope, problemIn: (String) -> String?) -> MacroAssistant

/** Asks an AI to change [macro]: the connected one, or without [hasAi] a chat app whose answer is pasted back. */
@Composable
internal fun ChangeDialog(macro: Macro, hasAi: Boolean, newAssistant: NewAssistant, onChanged: (Macro) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val private = remember { PrivateValues(macro) }
    val assistant = remember { newAssistant(scope) { problemInAnswer(it, private::restore) } }
    val state by assistant.state.collectAsState()
    var request by rememberSaveable { mutableStateOf("") }
    var asked by rememberSaveable { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }

    fun use(answer: String) = onChanged(private.restore(MacroText.read(answer)))

    fun prompt() = macroPrompt(resources).change(MacroText.write(private.masked), request, languageOf(resources))

    fun useChatApp() {
        assistant.reset()
        sharePrompt(context, prompt())
        asked = true
    }

    fun paste() {
        val answer = clipboard.getText()?.text.orEmpty()
        problem = problemInText(answer, resources, private::restore)
        if (problem == null) use(answer)
    }

    LaunchedEffect(state) { (state as? AssistantState.Done)?.let { use(it.answer) } }

    AlertDialog(
        // A stray tap must not throw away an answer that may already be paid for.
        onDismissRequest = { if (state != AssistantState.Working) onDismiss() },
        title = { Text(stringResource(R.string.change_with_ai)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.change_notice), style = MaterialTheme.typography.bodySmall)
                GulaTextField(
                    value = request,
                    onValueChange = { request = it },
                    label = stringResource(R.string.change_field),
                    singleLine = false,
                    modifier = Modifier.fillMaxWidth(),
                )
                val status = when (val current = state) {
                    AssistantState.Working -> stringResource(R.string.change_working)
                    is AssistantState.Failed -> stringResource(current.failure.message)
                    else -> problem ?: if (asked) stringResource(R.string.assistant_answer_hint) else null
                }
                if (status != null) Text(status, style = MaterialTheme.typography.bodyMedium)
                if (state is AssistantState.Failed) {
                    TextButton(onClick = ::useChatApp) { Text(stringResource(R.string.assistant_use_chat_app)) }
                }
            }
        },
        confirmButton = {
            if (asked) {
                TextButton(onClick = ::paste) { Text(stringResource(R.string.assistant_paste)) }
            } else {
                TextButton(
                    onClick = { if (hasAi) assistant.ask(prompt()) else useChatApp() },
                    enabled = request.isNotBlank() && state != AssistantState.Working,
                ) { Text(stringResource(R.string.change)) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
