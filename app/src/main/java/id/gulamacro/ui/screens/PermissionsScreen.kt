package id.gulamacro.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import id.gulamacro.R
import id.gulamacro.data.MacroRepository
import id.gulamacro.data.QuickRunStore
import id.gulamacro.ui.catalog.PluginCatalog
import id.gulamacro.ui.catalog.Requirement
import id.gulamacro.ui.catalog.appDetails
import id.gulamacro.ui.catalog.deviceOemBrand
import id.gulamacro.ui.catalog.openSettings
import id.gulamacro.ui.catalog.isGranted
import id.gulamacro.ui.catalog.nextPermissions
import id.gulamacro.ui.catalog.settingsIntent
import id.gulamacro.ui.theme.Coral
import id.gulamacro.ui.theme.Sky
import id.gulamacro.ui.theme.Success
import id.gulamacro.ui.components.AccentCard

@Composable
fun PermissionsScreen(repository: MacroRepository, quickRunStore: QuickRunStore, resumeTick: Int, onBack: () -> Unit) {
    val macros by repository.macros.collectAsState()
    val quickRun by quickRunStore.quickRun.collectAsState()
    val context = LocalContext.current
    val statuses = remember(macros, quickRun, resumeTick) {
        PluginCatalog.requirementsOf(macros, quickRun.macroIds).sortedBy { it.ordinal }.map { it to it.isGranted(context) }
    }

    val launcher = rememberLauncherForActivityResult(RequestMultiplePermissions()) { result ->
        // After repeated refusals Android stops showing the dialog, and only the app's settings page is left.
        val blocked = result.any { (permission, granted) ->
            !granted && !ActivityCompat.shouldShowRequestPermissionRationale(context as Activity, permission)
        }
        if (blocked) context.startActivity(appDetails(Uri.parse("package:${context.packageName}")))
    }

    SubScreen(title = stringResource(R.string.permissions), onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val brand = deviceOemBrand
            if (brand != null && statuses.isNotEmpty()) {
                item {
                    AccentCard(accent = Sky) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.oem_title, stringResource(brand.title)),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(stringResource(brand.instructions), style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { brand.openSettings(context) }) { Text(stringResource(R.string.open)) }
                    }
                }
            }
            if (statuses.isEmpty()) {
                item { Text(stringResource(R.string.permissions_none), style = MaterialTheme.typography.bodyMedium) }
            }
            items(statuses) { (requirement, granted) ->
                AccentCard(accent = if (granted) Success else Coral) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(requirement.title), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(requirement.description), style = MaterialTheme.typography.bodySmall)
                    }
                    if (granted) {
                        Text(stringResource(R.string.granted), color = Success, style = MaterialTheme.typography.labelMedium)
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
