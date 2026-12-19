package id.gulamacro

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color.TRANSPARENT
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import id.gulamacro.data.ThemeChoice
import id.gulamacro.ui.GulaNavigation
import id.gulamacro.ui.theme.GulaTheme

class MainActivity : ComponentActivity() {

    // Bumped on every resume so screens re-check permissions the user may have just granted in Settings.
    private val resumeTick = mutableIntStateOf(0)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        // Overriding the configuration reaches everything: Compose, values-night, system bars and Android's time picker.
        val night = when ((newBase.applicationContext as GulaApp).graph.settingsStore.settings.value.theme) {
            ThemeChoice.PHONE -> return
            ThemeChoice.LIGHT -> Configuration.UI_MODE_NIGHT_NO
            ThemeChoice.DARK -> Configuration.UI_MODE_NIGHT_YES
        }
        applyOverrideConfiguration(Configuration().apply { uiMode = night })
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val bars = SystemBarStyle.auto(TRANSPARENT, TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        // Otherwise Android may draw its own strip behind the navigation bar, in a color that does not match.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        super.onCreate(savedInstanceState)
        val graph = (application as GulaApp).graph
        setContent {
            val settings by graph.settingsStore.settings.collectAsState()
            GulaTheme(settings.palette) { GulaNavigation(graph, resumeTick.intValue) }
        }
    }

    override fun onResume() {
        super.onResume()
        (application as GulaApp).graph.automation.onResume()
        resumeTick.intValue++
    }
}
