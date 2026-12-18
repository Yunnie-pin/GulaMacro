package id.gulamacro.ui.editor

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import id.gulamacro.R
import id.gulamacro.plugins.hasPermission
import id.gulamacro.ui.catalog.DeviceValue
import id.gulamacro.ui.catalog.load
import kotlinx.coroutines.launch

/** Asks the phone for values on tap (and for permission only then), and offers them as chips. */
@Composable
fun DeviceValuePicker(source: DeviceValue, onPick: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var found by remember { mutableStateOf<List<String>?>(null) }
    var loading by remember { mutableStateOf(false) }
    var denied by remember { mutableStateOf(false) }

    fun load() = scope.launch {
        loading = true
        found = source.load(context)
        loading = false
    }

    val launcher = rememberLauncherForActivityResult(RequestMultiplePermissions()) { result ->
        denied = result.values.any { !it }
        if (!denied) load()
    }

    Column {
        TextButton(
            enabled = !loading,
            onClick = {
                val missing = source.permissions.filterNot(context::hasPermission)
                if (missing.isEmpty()) load() else launcher.launch(source.permissions.toTypedArray())
            },
        ) { Text(stringResource(if (loading) R.string.searching else source.label)) }
        when {
            denied -> Text(stringResource(R.string.device_value_denied), style = MaterialTheme.typography.bodySmall)
            found?.isEmpty() == true ->
                Text(stringResource(R.string.device_value_none), style = MaterialTheme.typography.bodySmall)
        }
        SuggestionChips(found.orEmpty(), onPick)
    }
}
