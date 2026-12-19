package id.gulamacro.ui.components

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import id.gulamacro.R

class MenuItem(@StringRes val text: Int, val enabled: Boolean = true, val onClick: () -> Unit)

/** The three dots of a top bar, for what is needed less often. */
@Composable
fun OverflowMenu(items: List<MenuItem>) {
    var expanded by remember { mutableStateOf(false) }
    IconButton(onClick = { expanded = true }) {
        Icon(Icons.Filled.MoreVert, stringResource(R.string.more_options))
    }
    ItemsMenu(items, expanded, onDismiss = { expanded = false })
}

@Composable
fun ItemsMenu(items: List<MenuItem>, expanded: Boolean, onDismiss: () -> Unit) =
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        items.forEach { item ->
            DropdownMenuItem(
                text = { Text(stringResource(item.text)) },
                enabled = item.enabled,
                onClick = {
                    onDismiss()
                    item.onClick()
                },
            )
        }
    }
