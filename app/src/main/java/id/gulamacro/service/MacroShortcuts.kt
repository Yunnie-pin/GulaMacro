package id.gulamacro.service

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import id.gulamacro.R
import id.gulamacro.core.model.Macro

/** Replaces the shortcuts shown when the user long-presses the app icon. */
fun publishShortcuts(context: Context, macros: List<Macro>) {
    val manager = context.getSystemService(ShortcutManager::class.java)
    val shortcuts = macros.take(manager.maxShortcutCountPerActivity).map { macro ->
        ShortcutInfo.Builder(context, macro.id)
            // Android rejects an empty label, and an imported macro may have no name.
            .setShortLabel(macro.name.ifBlank { context.getString(R.string.app_name) })
            .setIcon(Icon.createWithResource(context, R.mipmap.ic_launcher))
            .setIntent(
                Intent(context, RunMacroActivity::class.java)
                    .setAction(Intent.ACTION_RUN)
                    .putExtra(RunMacroActivity.EXTRA_MACRO_ID, macro.id),
            )
            .build()
    }
    manager.setDynamicShortcuts(shortcuts)
}
