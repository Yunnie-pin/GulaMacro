package id.gulamacro.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.data.VariableStore
import id.gulamacro.ui.catalog.PluginCatalog
import id.gulamacro.ui.catalog.PluginKind
import id.gulamacro.ui.components.AccentCard
import id.gulamacro.ui.editor.ConfigDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Lists the global variables; adding and editing reuse the "set variable" action's dialog. */
@Composable
fun VariablesScreen(store: VariableStore, onBack: () -> Unit) {
    val variables by store.variables.collectAsState()
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf<Map<String, String>?>(null) }

    fun persist(change: VariableStore.() -> Unit) {
        scope.launch(Dispatchers.IO) { store.change() }
    }

    SubScreen(
        title = stringResource(R.string.variables),
        onBack = onBack,
        actions = {
            IconButton(onClick = { editing = emptyMap() }) {
                Icon(Icons.Filled.Add, stringResource(R.string.new_variable))
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Text(stringResource(R.string.variables_hint), style = MaterialTheme.typography.bodyMedium) }
            if (variables.isEmpty()) {
                item { Text(stringResource(R.string.variables_empty), style = MaterialTheme.typography.bodyMedium) }
            }
            items(variables.toSortedMap().toList(), key = { (name, _) -> name }) { (name, value) ->
                AccentCard(
                    accent = MaterialTheme.colorScheme.primary,
                    onClick = { editing = mapOf("name" to name, "value" to value) },
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = value.ifEmpty { stringResource(R.string.variable_no_text) },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    IconButton(onClick = { persist { delete(name) } }) {
                        Icon(Icons.Filled.Delete, stringResource(R.string.delete))
                    }
                }
            }
        }
    }

    editing?.let { initial ->
        ConfigDialog(
            spec = checkNotNull(PluginCatalog.find(PluginKind.ACTION, "set_variable")),
            initial = initial,
            variableNames = emptyList(),
            triggerValues = emptyList(),
            onDismiss = { editing = null },
            onConfirm = { params ->
                editing = null
                persist { replace(initial["name"], params.getValue("name"), params["value"].orEmpty()) }
            },
        )
    }
}
