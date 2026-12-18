package id.gulamacro.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import id.gulamacro.ui.catalog.PluginSpec
import id.gulamacro.ui.theme.TealDark

/** Decorative: the plugin's name is always shown next to it, so screen readers skip the icon. */
@Composable
fun PluginIcon(spec: PluginSpec, modifier: Modifier = Modifier) {
    Icon(painterResource(spec.icon), contentDescription = null, modifier = modifier.size(24.dp), tint = TealDark)
}

/** Icon at the start of an [AccentCard]; a plugin this version does not know has none. */
@Composable
fun CardIcon(spec: PluginSpec?) {
    if (spec != null) PluginIcon(spec, Modifier.padding(end = 12.dp))
}
