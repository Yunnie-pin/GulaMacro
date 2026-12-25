package id.gulamacro.ui.catalog

import id.gulamacro.R
import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.model.Macro
import id.gulamacro.core.model.flattened
import id.gulamacro.plugins.actions.IncrementVariableAction
import id.gulamacro.plugins.triggers.INTERVAL_HOURS
import id.gulamacro.plugins.triggers.LocationTrigger
import id.gulamacro.ui.catalog.PluginGroup.ALERTS
import id.gulamacro.ui.catalog.PluginGroup.APPS
import id.gulamacro.ui.catalog.PluginGroup.CONNECTIONS
import id.gulamacro.ui.catalog.PluginGroup.LOGIC
import id.gulamacro.ui.catalog.PluginGroup.PHONE
import id.gulamacro.ui.catalog.PluginKind.ACTION
import id.gulamacro.ui.catalog.PluginKind.CONSTRAINT
import id.gulamacro.ui.catalog.PluginKind.TRIGGER

/** What the editor can offer. Each entry mirrors a plugin registered in AppGraph, except "if", which the engine runs. */
object PluginCatalog {

    private val belowAbove = Field.Options(
        "op",
        R.string.field_condition,
        listOf(Choice("below", R.string.choice_below), Choice("above", R.string.choice_above)),
    )
    private val percent = Field.Number("percent", R.string.field_percent, 0..100)
    private val onOff = Field.Options(
        "state",
        R.string.field_state,
        listOf(Choice("on", R.string.choice_on), Choice("off", R.string.choice_off)),
    )
    private val connectedDisconnected = Field.Options(
        "state",
        R.string.field_state,
        listOf(Choice("connected", R.string.choice_connected), Choice("disconnected", R.string.choice_disconnected)),
    )
    private val days = Field.Days("days", R.string.field_days)
    private val variable = Field.Variable("name", R.string.field_variable)
    private val variableValue = Field.Text("value", R.string.field_value, optional = true)
    private val extras = Field.Pairs("extras", R.string.field_extras, separator = '=')
    private val optionalApp = Field.App("package", R.string.field_app_optional, optional = true)
    private val stateData = listOf("state")

    val all: List<PluginSpec> = listOf(
        PluginSpec(
            "time", TRIGGER, PHONE, R.drawable.plugin_clock,
            R.string.trigger_time, R.string.trigger_time_desc,
            listOf(Field.Time("time", R.string.field_time), days),
            Requirement.EXACT_ALARM,
        ),
        PluginSpec(
            "interval", TRIGGER, PHONE, R.drawable.plugin_hourglass,
            R.string.trigger_interval, R.string.trigger_interval_desc,
            listOf(Field.Number("hours", R.string.field_interval_hours, INTERVAL_HOURS)),
            Requirement.EXACT_ALARM,
            summary = R.string.summary_interval,
        ),
        PluginSpec(
            "boot", TRIGGER, PHONE, R.drawable.plugin_power,
            R.string.trigger_boot, R.string.trigger_boot_desc,
        ),
        PluginSpec(
            "battery_level", TRIGGER, PHONE, R.drawable.plugin_battery,
            R.string.trigger_battery_level, R.string.trigger_battery_level_desc,
            listOf(belowAbove, percent),
            data = listOf("percent"),
            summary = R.string.summary_battery,
        ),
        PluginSpec(
            "charging", TRIGGER, PHONE, R.drawable.plugin_bolt,
            R.string.trigger_charging, R.string.trigger_charging_desc,
            listOf(connectedDisconnected),
            data = stateData,
        ),
        PluginSpec(
            "screen", TRIGGER, PHONE, R.drawable.plugin_phone,
            R.string.trigger_screen, R.string.trigger_screen_desc,
            listOf(onOff),
            data = stateData,
        ),
        PluginSpec(
            "bluetooth", TRIGGER, CONNECTIONS, R.drawable.plugin_bluetooth,
            R.string.trigger_bluetooth, R.string.trigger_bluetooth_desc,
            listOf(onOff),
            data = stateData,
        ),
        PluginSpec(
            "wifi", TRIGGER, CONNECTIONS, R.drawable.plugin_wifi,
            R.string.trigger_wifi, R.string.trigger_wifi_desc,
            listOf(connectedDisconnected),
            data = stateData,
        ),

        PluginSpec(
            "wifi_network", TRIGGER, CONNECTIONS, R.drawable.plugin_router,
            R.string.trigger_wifi_network, R.string.trigger_wifi_network_desc,
            listOf(Field.FromDevice("ssid", R.string.field_ssid, DeviceValue.CURRENT_WIFI), connectedDisconnected),
            Requirement.LOCATION,
            data = listOf("state", "ssid"),
        ),
        PluginSpec(
            "bluetooth_device", TRIGGER, CONNECTIONS, R.drawable.plugin_headphones,
            R.string.trigger_bluetooth_device, R.string.trigger_bluetooth_device_desc,
            listOf(Field.FromDevice("device", R.string.field_device, DeviceValue.PAIRED_DEVICES), connectedDisconnected),
            Requirement.BLUETOOTH,
            data = listOf("state", "device"),
        ),
        PluginSpec(
            "location", TRIGGER, CONNECTIONS, R.drawable.plugin_pin,
            R.string.trigger_location, R.string.trigger_location_desc,
            listOf(
                Field.FromDevice("place", R.string.field_place, DeviceValue.CURRENT_PLACE),
                Field.Number("radius", R.string.field_radius, LocationTrigger.RADIUS),
                Field.Options(
                    "state",
                    R.string.field_state,
                    listOf(Choice("enter", R.string.choice_enter), Choice("exit", R.string.choice_exit)),
                ),
            ),
            Requirement.LOCATION,
            data = stateData,
            summary = R.string.summary_location,
            briefSummary = R.string.summary_location_brief,
        ),
        PluginSpec(
            "notification", TRIGGER, APPS, R.drawable.plugin_bell,
            R.string.trigger_notification, R.string.trigger_notification_desc,
            listOf(
                optionalApp,
                Field.Text("contains", R.string.field_contains, optional = true),
                Field.Text("excludes", R.string.field_excludes, optional = true, summary = R.string.summary_excludes),
            ),
            Requirement.NOTIFICATION_ACCESS,
            data = listOf("app", "title", "text"),
        ),
        PluginSpec(
            "app_opened", TRIGGER, APPS, R.drawable.plugin_launch,
            R.string.trigger_app_opened, R.string.trigger_app_opened_desc,
            listOf(
                Field.App("package", R.string.field_app),
                Field.Options(
                    "state",
                    R.string.field_state,
                    listOf(Choice("opened", R.string.choice_opened), Choice("closed", R.string.choice_closed)),
                ),
            ),
            Requirement.ACCESSIBILITY,
            data = listOf("app", "state"),
        ),

        PluginSpec(
            "time_range", CONSTRAINT, PHONE, R.drawable.plugin_clock,
            R.string.constraint_time_range, R.string.constraint_time_range_desc,
            listOf(Field.Time("from", R.string.field_from), Field.Time("to", R.string.field_to)),
            summary = R.string.summary_time_range,
        ),
        PluginSpec(
            "day_of_week", CONSTRAINT, PHONE, R.drawable.plugin_calendar,
            R.string.constraint_day_of_week, R.string.constraint_day_of_week_desc,
            listOf(days),
        ),
        PluginSpec(
            "battery_level", CONSTRAINT, PHONE, R.drawable.plugin_battery,
            R.string.constraint_battery_level, R.string.constraint_battery_level_desc,
            listOf(belowAbove, percent),
            summary = R.string.summary_battery,
        ),
        PluginSpec(
            "charging_state", CONSTRAINT, PHONE, R.drawable.plugin_bolt,
            R.string.constraint_charging_state, R.string.constraint_charging_state_desc,
            listOf(
                Field.Options(
                    "state",
                    R.string.field_state,
                    listOf(Choice("charging", R.string.choice_charging), Choice("discharging", R.string.choice_discharging)),
                ),
            ),
        ),

        PluginSpec(
            "variable", CONSTRAINT, LOGIC, R.drawable.plugin_braces,
            R.string.constraint_variable, R.string.constraint_variable_desc,
            listOf(
                variable,
                Field.Options(
                    "op",
                    R.string.field_condition,
                    listOf(
                        Choice("equals", R.string.choice_equals),
                        Choice("not_equals", R.string.choice_not_equals),
                        Choice("greater", R.string.choice_greater),
                        Choice("less", R.string.choice_less),
                    ),
                ),
                variableValue,
            ),
            summary = R.string.summary_compare,
        ),

        PluginSpec(
            ActionConfig.IF, ACTION, LOGIC, R.drawable.plugin_branch,
            R.string.action_if, R.string.action_if_desc,
        ),
        PluginSpec(
            "notify", ACTION, ALERTS, R.drawable.plugin_bell,
            R.string.action_notify, R.string.action_notify_desc,
            listOf(Field.Text("title", R.string.field_title), Field.Text("text", R.string.field_text, optional = true)),
            Requirement.NOTIFICATIONS,
        ),
        PluginSpec(
            "vibrate", ACTION, ALERTS, R.drawable.plugin_vibrate,
            R.string.action_vibrate, R.string.action_vibrate_desc,
            listOf(Field.Number("millis", R.string.field_vibrate_millis, 1..5000)),
            summary = R.string.summary_millis,
        ),
        PluginSpec(
            "play_sound", ACTION, ALERTS, R.drawable.plugin_note,
            R.string.action_play_sound, R.string.action_play_sound_desc,
        ),
        PluginSpec(
            "ringer_mode", ACTION, ALERTS, R.drawable.plugin_volume,
            R.string.action_ringer_mode, R.string.action_ringer_mode_desc,
            listOf(
                Field.Options(
                    "mode",
                    R.string.field_mode,
                    listOf(
                        Choice("normal", R.string.choice_normal),
                        Choice("vibrate", R.string.choice_vibrate),
                        Choice("silent", R.string.choice_silent),
                    ),
                ),
            ),
            Requirement.DO_NOT_DISTURB,
        ),
        PluginSpec(
            "launch_app", ACTION, APPS, R.drawable.plugin_launch,
            R.string.action_launch_app, R.string.action_launch_app_desc,
            listOf(Field.App("package", R.string.field_app)),
            Requirement.OVERLAY,
        ),
        PluginSpec(
            "flashlight", ACTION, PHONE, R.drawable.plugin_flashlight,
            R.string.action_flashlight, R.string.action_flashlight_desc,
            listOf(onOff),
        ),
        PluginSpec(
            "brightness", ACTION, PHONE, R.drawable.plugin_sun,
            R.string.action_brightness, R.string.action_brightness_desc,
            listOf(Field.Number("percent", R.string.field_percent, 0..100)),
            Requirement.WRITE_SETTINGS,
            summary = R.string.summary_percent,
        ),
        PluginSpec(
            "delay", ACTION, LOGIC, R.drawable.plugin_hourglass,
            R.string.action_delay, R.string.action_delay_desc,
            listOf(Field.Duration("millis", R.string.field_delay, 0..3_600_000)),
        ),
        PluginSpec(
            "set_variable", ACTION, LOGIC, R.drawable.plugin_pencil,
            R.string.action_set_variable, R.string.action_set_variable_desc,
            listOf(variable, variableValue),
            summary = R.string.summary_set_variable,
        ),
        PluginSpec(
            "increment_variable", ACTION, LOGIC, R.drawable.plugin_plus_minus,
            R.string.action_increment_variable, R.string.action_increment_variable_desc,
            listOf(variable, Field.Number("by", R.string.field_increment_by, IncrementVariableAction.BY_RANGE)),
            summary = R.string.summary_increment,
        ),
        PluginSpec(
            "read_status", ACTION, PHONE, R.drawable.plugin_gauge,
            R.string.action_read_status, R.string.action_read_status_desc,
            listOf(Field.Variable("name", R.string.field_status_variable)),
        ),
        PluginSpec(
            "http_request", ACTION, APPS, R.drawable.plugin_globe,
            R.string.action_http_request, R.string.action_http_request_desc,
            listOf(
                Field.Options(
                    "method",
                    R.string.field_method,
                    listOf(Choice("GET", R.string.choice_get), Choice("POST", R.string.choice_post)),
                ),
                Field.Text("url", R.string.field_url, escape = "url"),
                Field.Text("body", R.string.field_body, optional = true, multiline = true, escape = "json"),
                Field.Pairs("headers", R.string.field_headers, separator = ':'),
                Field.Variable("save_to", R.string.field_save_to, optional = true),
            ),
        ),
        PluginSpec(
            "start_activity", ACTION, APPS, R.drawable.plugin_link,
            R.string.action_start_activity, R.string.action_start_activity_desc,
            listOf(
                Field.Text("data", R.string.field_link, optional = true, escape = "url"),
                optionalApp,
                Field.Text("action", R.string.field_intent_action_optional, optional = true),
                extras,
            ),
            Requirement.OVERLAY,
        ),
        PluginSpec(
            "send_broadcast", ACTION, APPS, R.drawable.plugin_broadcast,
            R.string.action_send_broadcast, R.string.action_send_broadcast_desc,
            listOf(Field.Text("action", R.string.field_intent_action), optionalApp, extras),
        ),
        PluginSpec(
            "global_action", ACTION, PHONE, R.drawable.plugin_phone,
            R.string.action_global_action, R.string.action_global_action_desc,
            listOf(
                Field.Options(
                    "button",
                    R.string.field_button,
                    listOf(
                        Choice("back", R.string.choice_back),
                        Choice("home", R.string.choice_home),
                        Choice("recents", R.string.choice_recents),
                        Choice("notifications", R.string.choice_notifications),
                        Choice("lock", R.string.choice_lock),
                    ),
                ),
            ),
            Requirement.ACCESSIBILITY,
        ),
        PluginSpec(
            "tap_text", ACTION, APPS, R.drawable.plugin_tap,
            R.string.action_tap_text, R.string.action_tap_text_desc,
            listOf(Field.App("package", R.string.field_app), Field.Text("text", R.string.field_tap_text)),
            Requirement.ACCESSIBILITY,
        ),
    )

    fun ofKind(kind: PluginKind): List<PluginSpec> = all.filter { it.kind == kind }

    fun find(kind: PluginKind, type: String): PluginSpec? = all.firstOrNull { it.kind == kind && it.type == type }

    /** The first type in [macro] that this version does not know or whose params are wrong, or null when all are fine. */
    fun problemIn(macro: Macro): String? {
        val actions = macro.actions.flattened()
        val configs = macro.triggers.map { Triple(TRIGGER, it.type, it.params) } +
            (macro.constraints + actions.mapNotNull { it.condition }).map { Triple(CONSTRAINT, it.type, it.params) } +
            actions.map { Triple(ACTION, it.type, it.params) }
        return configs.firstOrNull { (kind, type, params) -> find(kind, type)?.isValid(params) != true }?.second
            ?: ActionConfig.IF.takeIf { actions.any { it.type == ActionConfig.IF && it.condition == null } }
    }

    /** Whether someone who did not write this config should look at it: it names something of their own, or acts outside the app. */
    fun isWorthChecking(kind: PluginKind, type: String, params: Map<String, String>): Boolean =
        type in actsOutside || find(kind, type)?.fields.orEmpty().any { (it is Field.App || it.isPrivate) && !params[it.key].isNullOrBlank() }

    private val actsOutside = setOf("http_request", "send_broadcast", "tap_text")

    /**
     * Special permissions the macros need: everything for enabled ones, only the actions for macros run by hand
     * ([manualIds]). Any enabled macro needs unrestricted battery, and Xiaomi has its own permission on top of the overlay.
     */
    fun requirementsOf(macros: List<Macro>, manualIds: Set<String>, brand: OemBrand?): Set<Requirement> {
        val common = commonRequirementsOf(macros, manualIds)
        return if (brand == OemBrand.XIAOMI && Requirement.OVERLAY in common) common + Requirement.BACKGROUND_WINDOWS else common
    }

    private fun commonRequirementsOf(macros: List<Macro>, manualIds: Set<String>): Set<Requirement> {
        val enabled = macros.filter { it.enabled }
        val manual = macros.filter { it.id in manualIds }
            .flatMap { it.actions.flattened() }
            .mapNotNull { find(ACTION, it.type)?.requirement }
            .toSet()
        if (enabled.isEmpty()) return manual
        val types = enabled.flatMap { macro ->
            macro.triggers.map { TRIGGER to it.type } +
                macro.constraints.map { CONSTRAINT to it.type } +
                macro.actions.flattened().map { ACTION to it.type }
        }
        return types.mapNotNull { (kind, type) -> find(kind, type)?.requirement }.toSet() + manual +
            Requirement.BATTERY_OPTIMIZATION
    }
}
