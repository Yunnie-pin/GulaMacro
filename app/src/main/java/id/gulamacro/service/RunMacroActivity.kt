package id.gulamacro.service

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import id.gulamacro.GulaApp
import id.gulamacro.R

/** Invisible target of launcher shortcuts, which can only start activities: runs the macro and closes. */
class RunMacroActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val graph = (application as GulaApp).graph
        val id = intent.getStringExtra(EXTRA_MACRO_ID)
        val macro = graph.macroRepository.macros.value.firstOrNull { it.id == id }
        val message = if (macro == null) {
            // A shortcut pinned to the home screen outlives its macro.
            getString(R.string.shortcut_macro_deleted)
        } else {
            graph.engine.runNow(macro)
            getString(R.string.shortcut_running, macro.name)
        }
        Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
        finish()
    }

    companion object {
        const val EXTRA_MACRO_ID = "macro_id"
    }
}
