package id.gulamacro.ui.screens

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.core.model.Macro
import id.gulamacro.data.LogEntry
import id.gulamacro.ui.catalog.MAX_SHARED
import id.gulamacro.ui.catalog.logText
import java.time.ZoneId

/** Shows exactly what is about to be shared, since it leaves the phone. */
@Composable
internal fun ShareLogDialog(entries: List<LogEntry>, macros: List<Macro>, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val text = remember { "${phoneText(context)}\n\n${logText(entries, macros, ZoneId.systemDefault())}" }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.share_log)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.share_log_notice, MAX_SHARED), style = MaterialTheme.typography.bodyMedium)
                Text(text, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val share = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                    context.startActivity(Intent.createChooser(share, null))
                    onDismiss()
                },
            ) { Text(stringResource(R.string.share)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Many problems belong to one version or one maker's Android. */
private fun phoneText(context: Context): String {
    val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName
    return "GulaMacro $version, Android ${Build.VERSION.RELEASE}, ${Build.MANUFACTURER}"
}
