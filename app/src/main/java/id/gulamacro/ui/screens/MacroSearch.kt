package id.gulamacro.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.ui.components.GulaTextField

/** Search field above the macro list, with a chip for every tag in use. */
@Composable
internal fun MacroSearch(
    query: String,
    onQueryChange: (String) -> Unit,
    tags: List<String>,
    selected: List<String>,
    onSelectedChange: (List<String>) -> Unit,
) = Column(Modifier.padding(horizontal = 16.dp)) {
    val focus = remember { FocusRequester() }
    // Not when coming back to an earlier search, where the keyboard would cover the results.
    LaunchedEffect(Unit) { if (query.isEmpty() && selected.isEmpty()) focus.requestFocus() }

    GulaTextField(query, onQueryChange, stringResource(R.string.search), Modifier.fillMaxWidth().focusRequester(focus))
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        tags.forEach { tag ->
            FilterChip(
                selected = tag in selected,
                onClick = { onSelectedChange(if (tag in selected) selected - tag else selected + tag) },
                label = { Text(tag) },
            )
        }
    }
}
