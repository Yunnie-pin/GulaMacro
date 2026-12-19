package id.gulamacro.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import id.gulamacro.ui.catalog.PluginSpec

/** Decorative: the plugin's name is always shown next to it, so screen readers skip the icon. */
@Composable
fun PluginIcon(spec: PluginSpec, modifier: Modifier = Modifier) {
    Icon(
        painter = painterResource(spec.icon),
        contentDescription = null,
        modifier = modifier
            .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.small)
            .padding(6.dp)
            .size(24.dp),
        tint = MaterialTheme.colorScheme.onPrimaryContainer,
    )
}

/** Icon at the start of an [AccentCard]; a plugin this version does not know has none. */
@Composable
fun CardIcon(spec: PluginSpec?) {
    if (spec != null) PluginIcon(spec, Modifier.padding(end = 12.dp))
}
