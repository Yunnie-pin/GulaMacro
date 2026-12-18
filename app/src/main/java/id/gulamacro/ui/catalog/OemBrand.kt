package id.gulamacro.ui.catalog

import androidx.annotation.StringRes
import id.gulamacro.R

/**
 * Phone brands whose own battery managers stop background apps beyond stock Android.
 * Screens are vendor-specific and undocumented, so several known locations are tried in order
 * (source: dontkillmyapp.com). The user's setting cannot be read back, so this is guidance only.
 */
enum class OemBrand(
    private val manufacturers: Set<String>,
    @StringRes val title: Int,
    @StringRes val instructions: Int,
    val screens: List<Pair<String, String>>,
) {
    XIAOMI(
        setOf("xiaomi", "redmi", "poco"),
        R.string.oem_xiaomi,
        R.string.oem_xiaomi_steps,
        listOf("com.miui.securitycenter" to "com.miui.permcenter.autostart.AutoStartManagementActivity"),
    ),
    OPPO(
        setOf("oppo", "realme", "oneplus"),
        R.string.oem_oppo,
        R.string.oem_oppo_steps,
        listOf(
            "com.coloros.safecenter" to "com.coloros.safecenter.permission.startup.StartupAppListActivity",
            "com.coloros.safecenter" to "com.coloros.safecenter.startupapp.StartupAppListActivity",
            "com.oppo.safe" to "com.oppo.safe.permission.startup.StartupAppListActivity",
        ),
    ),
    VIVO(
        setOf("vivo", "iqoo"),
        R.string.oem_vivo,
        R.string.oem_vivo_steps,
        listOf(
            "com.vivo.permissionmanager" to "com.vivo.permissionmanager.activity.BgStartUpManagerActivity",
            "com.iqoo.secure" to "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager",
        ),
    ),
    SAMSUNG(
        setOf("samsung"),
        R.string.oem_samsung,
        R.string.oem_samsung_steps,
        listOf("com.samsung.android.lool" to "com.samsung.android.sm.ui.battery.BatteryActivity"),
    ),
    ;

    companion object {
        fun of(manufacturer: String): OemBrand? = manufacturer.trim().lowercase().let { name ->
            entries.firstOrNull { name in it.manufacturers }
        }
    }
}
