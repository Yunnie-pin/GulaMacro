package id.gulamacro

import android.graphics.Color.TRANSPARENT
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableIntStateOf
import id.gulamacro.ui.GulaNavigation
import id.gulamacro.ui.theme.GulaTheme

class MainActivity : ComponentActivity() {

    // Bumped on every resume so screens re-check permissions the user may have just granted in Settings.
    private val resumeTick = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        val lightBars = SystemBarStyle.light(TRANSPARENT, TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = lightBars, navigationBarStyle = lightBars)
        super.onCreate(savedInstanceState)
        val graph = (application as GulaApp).graph
        setContent { GulaTheme { GulaNavigation(graph, resumeTick.intValue) } }
    }

    override fun onResume() {
        super.onResume()
        (application as GulaApp).graph.automation.onResume()
        resumeTick.intValue++
    }
}
