package id.gulamacro.service

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import id.gulamacro.GulaApp
import id.gulamacro.MainActivity
import id.gulamacro.R
import id.gulamacro.core.model.Macro
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** A Quick Settings tile that runs the macro assigned to [slot], or opens the app while none is. */
abstract class MacroTileService(private val slot: Int) : TileService() {

    private val scope = MainScope()
    private var updates: Job? = null
    private val graph get() = (application as GulaApp).graph

    override fun onStartListening() {
        updates?.cancel()
        updates = scope.launch {
            combine(
                graph.quickRunStore.quickRun,
                graph.macroRepository.macros,
                graph.engine.running,
            ) { quickRun, macros, running ->
                val macro = quickRun.tileMacro(slot, macros)
                macro to (macro?.id in running)
            }.collect { (macro, running) -> show(macro, running) }
        }
    }

    override fun onStopListening() {
        updates?.cancel()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onClick() {
        val macro = graph.quickRunStore.quickRun.value.tileMacro(slot, graph.macroRepository.macros.value)
        if (macro == null) openApp() else graph.engine.runNow(macro)
    }

    private fun show(macro: Macro?, running: Boolean) {
        val tile = qsTile ?: return
        tile.label = macro?.name ?: getString(R.string.tile_unassigned)
        tile.state = if (running) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    // Android 14 rejects the Intent overload, older versions only have that one.
    @SuppressLint("StartActivityAndCollapseDeprecated")
    @Suppress("DEPRECATION")
    private fun openApp() {
        val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE))
        } else {
            startActivityAndCollapse(intent)
        }
    }
}

// The system needs one service class per tile.
class MacroTile1 : MacroTileService(slot = 0)

class MacroTile2 : MacroTileService(slot = 1)

class MacroTile3 : MacroTileService(slot = 2)
