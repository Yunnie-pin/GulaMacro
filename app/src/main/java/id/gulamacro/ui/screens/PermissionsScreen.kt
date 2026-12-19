package id.gulamacro.ui.screens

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
import id.gulamacro.R
import id.gulamacro.data.MacroRepository
import id.gulamacro.data.QuickRunStore
import id.gulamacro.ui.catalog.PluginCatalog
import id.gulamacro.ui.catalog.deviceOemBrand
import id.gulamacro.ui.catalog.openSettings
import id.gulamacro.ui.catalog.isGranted
import id.gulamacro.ui.theme.Sky
import id.gulamacro.ui.components.AccentCard
import id.gulamacro.ui.components.RequirementCard

@Composable
fun PermissionsScreen(repository: MacroRepository, quickRunStore: QuickRunStore, resumeTick: Int, onBack: () -> Unit) {
    val macros by repository.macros.collectAsState()
    val quickRun by quickRunStore.quickRun.collectAsState()
    val context = LocalContext.current
    val statuses = remember(macros, quickRun, resumeTick) {
        PluginCatalog.requirementsOf(macros, quickRun.macroIds, deviceOemBrand)
            .sortedBy { it.ordinal }
            .map { it to it.isGranted(context) }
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
            items(statuses) { (requirement, granted) -> RequirementCard(requirement, granted) }
        }
    }
}
