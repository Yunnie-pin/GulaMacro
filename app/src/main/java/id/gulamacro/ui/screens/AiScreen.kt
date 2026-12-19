package id.gulamacro.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.data.AiClient
import id.gulamacro.data.AiConnection
import id.gulamacro.data.AiConnectionStore
import id.gulamacro.data.AiProvider
import id.gulamacro.data.AssistantException
import id.gulamacro.ui.components.GoldButton
import id.gulamacro.ui.components.GulaTextField
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Says what is sent, to whom and who pays, before there is a connection to send anything with. */
@Composable
internal fun AiScreen(store: AiConnectionStore, client: AiClient, onBack: () -> Unit) {
    val hasConnection by store.hasConnection.collectAsState()
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    // Not saveable: that would write the key to the saved state of the screen.
    var draft by remember { mutableStateOf(newConnection(AiProvider.CLAUDE)) }
    var choosingProvider by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var models by remember { mutableStateOf(emptyList<String>()) }

    LaunchedEffect(Unit) { withContext(Dispatchers.IO) { store.read() }?.let { draft = it } }

    fun loadModels() {
        val asked = draft
        loading = true
        scope.launch {
            try {
                val found = client.models(asked)
                if (draft.address == asked.address) models = found
            } catch (e: AssistantException) {
                snackbar.showSnackbar(resources.getString(e.failure.message))
            } finally {
                loading = false
            }
        }
    }

    fun save() {
        scope.launch {
            if (withContext(Dispatchers.IO) { store.save(draft) }) onBack() else snackbar.showSnackbar(resources.getString(R.string.ai_save_failed))
        }
    }

    SubScreen(stringResource(R.string.setting_ai), onBack, snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Text(stringResource(R.string.ai_notice), style = MaterialTheme.typography.bodyMedium) }
            item {
                SettingCard(stringResource(R.string.ai_provider), stringResource(draft.provider.label)) { choosingProvider = true }
            }
            if (draft.provider == AiProvider.CUSTOM) {
                item { AddressField(draft.address) { draft = draft.copy(address = it, key = "") } }
            }
            item { KeyField(draft) { draft = draft.copy(key = it) } }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    GulaTextField(
                        value = draft.model,
                        onValueChange = { draft = draft.copy(model = it.trim()) },
                        label = stringResource(R.string.ai_model),
                        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = ::loadModels, enabled = draft.canListModels && !loading) {
                        Text(stringResource(if (loading) R.string.ai_models_loading else R.string.ai_models_show))
                    }
                }
            }
            items(matchingModels(models, draft.model), key = { it }) { model ->
                ModelRow(model) {
                    draft = draft.copy(model = model)
                    models = emptyList()
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    GoldButton(stringResource(R.string.save), onClick = ::save, enabled = draft.isComplete)
                    if (hasConnection) {
                        TextButton(onClick = {
                            draft = newConnection(AiProvider.CLAUDE)
                            scope.launch(Dispatchers.IO) { store.delete() }
                        }) { Text(stringResource(R.string.remove)) }
                    }
                }
            }
        }
    }

    if (choosingProvider) {
        ChoiceDialog(
            title = R.string.ai_provider,
            options = AiProvider.entries,
            selected = draft.provider,
            label = { stringResource(it.label) },
            onPick = { provider ->
                if (provider != draft.provider) {
                    draft = newConnection(provider)
                    models = emptyList()
                }
            },
            onDismiss = { choosingProvider = false },
        )
    }
}

/** Without a key: the one of the last service must not reach another. */
private fun newConnection(provider: AiProvider) = AiConnection(provider, provider.address, provider.defaultModel, key = "")

/** The [typed] text filters the list, unless it already is one of the [models]. */
internal fun matchingModels(models: List<String>, typed: String): List<String> =
    if (typed in models) models else models.filter { it.contains(typed, ignoreCase = true) }

@Composable
private fun AddressField(address: String, onChange: (String) -> Unit) = GulaTextField(
    value = address,
    onValueChange = { onChange(it.trim()) },
    label = stringResource(R.string.ai_address),
    isError = address.isNotEmpty() && !AiConnection.isSafeAddress(address),
    supportingText = stringResource(R.string.ai_address_hint),
    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri),
    modifier = Modifier.fillMaxWidth(),
)

@Composable
private fun KeyField(draft: AiConnection, onChange: (String) -> Unit) = GulaTextField(
    value = draft.key,
    onValueChange = { onChange(it.trim()) },
    label = stringResource(R.string.ai_key),
    supportingText = if (draft.provider == AiProvider.CUSTOM) {
        stringResource(R.string.ai_key_optional)
    } else {
        stringResource(R.string.ai_key_hint, draft.provider.website)
    },
    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password),
    visualTransformation = PasswordVisualTransformation(),
    modifier = Modifier.fillMaxWidth(),
)

@Composable
private fun ModelRow(model: String, onClick: () -> Unit) = Text(
    text = model,
    style = MaterialTheme.typography.bodyMedium,
    modifier = Modifier
        .fillMaxWidth()
        .clickable(onClick = onClick)
        .heightIn(min = 48.dp)
        .wrapContentHeight(),
)

private val AiProvider.label: Int
    get() = when (this) {
        AiProvider.CLAUDE -> R.string.ai_claude
        AiProvider.OPENAI -> R.string.ai_openai
        AiProvider.GEMINI -> R.string.ai_gemini
        AiProvider.DEEPSEEK -> R.string.ai_deepseek
        AiProvider.OPENROUTER -> R.string.ai_openrouter
        AiProvider.CUSTOM -> R.string.ai_custom
    }
