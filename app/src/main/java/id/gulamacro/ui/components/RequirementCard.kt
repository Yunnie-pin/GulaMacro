package id.gulamacro.ui.components

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import id.gulamacro.R
import id.gulamacro.ui.catalog.Requirement
import id.gulamacro.ui.catalog.appDetails
import id.gulamacro.ui.catalog.nextPermissions
import id.gulamacro.ui.catalog.settingsIntent
import id.gulamacro.ui.theme.Coral
import id.gulamacro.ui.theme.Success

/** A permission with its state, or a button that asks for it. */
@Composable
fun RequirementCard(requirement: Requirement, granted: Boolean) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(RequestMultiplePermissions()) { result ->
        // After repeated refusals Android stops showing the dialog, and only the app's settings page is left.
        val blocked = result.any { (permission, allowed) ->
            !allowed && !ActivityCompat.shouldShowRequestPermissionRationale(context as Activity, permission)
        }
        if (blocked) context.startActivity(appDetails(Uri.parse("package:${context.packageName}")))
    }

    AccentCard(accent = if (granted) Success else Coral) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(requirement.title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(requirement.description), style = MaterialTheme.typography.bodySmall)
        }
        if (granted) {
            Text(stringResource(R.string.granted), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
        } else {
            TextButton(
                onClick = {
                    val permissions = requirement.nextPermissions(context)
                    if (permissions.isEmpty()) {
                        openSettings(context, requirement)
                    } else {
                        launcher.launch(permissions.toTypedArray())
                    }
                },
            ) { Text(stringResource(R.string.grant)) }
        }
    }
}

private fun openSettings(context: Context, requirement: Requirement) {
    // Some OEM builds drop these settings screens; the app details page always exists.
    try {
        context.startActivity(requirement.settingsIntent(context))
    } catch (e: ActivityNotFoundException) {
        context.startActivity(appDetails(Uri.parse("package:${context.packageName}")))
    }
}
