package id.gulamacro.ui.catalog

import androidx.annotation.StringRes
import id.gulamacro.R
import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.model.ConstraintConfig
import id.gulamacro.core.model.Macro
import id.gulamacro.core.model.TriggerConfig

/** A ready-made macro. Kept in code, not a JSON asset, so its texts stay translatable string resources. */
class MacroTemplate(
    @StringRes val name: Int,
    @StringRes val description: Int,
    private val triggers: List<TriggerConfig>,
    private val constraints: List<ConstraintConfig> = emptyList(),
    private val actions: (text: (Int) -> String) -> List<ActionConfig>,
) {
    /** The template as a macro; the editor gives it a real id. */
    fun toMacro(text: (Int) -> String) = Macro(
        id = "",
        name = text(name),
        triggers = triggers,
        constraints = constraints,
        actions = actions(text),
    )
}

object MacroTemplates {
    private fun notify(text: (Int) -> String, @StringRes title: Int, @StringRes body: Int) =
        ActionConfig("notify", mapOf("title" to text(title), "text" to text(body)))

    private fun ringer(mode: String) = listOf(ActionConfig("ringer_mode", mapOf("mode" to mode)))

    val all: List<MacroTemplate> = listOf(
        MacroTemplate(
            R.string.template_silent_night,
            R.string.template_silent_night_desc,
            triggers = listOf(TriggerConfig("time", mapOf("time" to "22:00"))),
        ) { ringer("silent") },
        MacroTemplate(
            R.string.template_sound_morning,
            R.string.template_sound_morning_desc,
            triggers = listOf(TriggerConfig("time", mapOf("time" to "06:30"))),
        ) { ringer("normal") },
        MacroTemplate(
            R.string.template_low_battery,
            R.string.template_low_battery_desc,
            triggers = listOf(TriggerConfig("battery_level", mapOf("op" to "below", "percent" to "15"))),
        ) { text ->
            listOf(
                notify(text, R.string.template_low_battery_title, R.string.template_low_battery_text),
                ActionConfig("vibrate", mapOf("millis" to "300")),
            )
        },
        MacroTemplate(
            R.string.template_charged,
            R.string.template_charged_desc,
            triggers = listOf(TriggerConfig("battery_level", mapOf("op" to "above", "percent" to "90"))),
            constraints = listOf(ConstraintConfig("charging_state", mapOf("state" to "charging"))),
        ) { text -> listOf(notify(text, R.string.template_charged_title, R.string.template_charged_text)) },
        MacroTemplate(
            R.string.template_night_charging,
            R.string.template_night_charging_desc,
            triggers = listOf(TriggerConfig("charging", mapOf("state" to "connected"))),
            constraints = listOf(ConstraintConfig("time_range", mapOf("from" to "22:00", "to" to "06:00"))),
        ) { ringer("silent") },
        MacroTemplate(
            R.string.template_weekday_alarm,
            R.string.template_weekday_alarm_desc,
            triggers = listOf(TriggerConfig("time", mapOf("time" to "06:00", "days" to "MON,TUE,WED,THU,FRI"))),
        ) { text ->
            listOf(
                ActionConfig("play_sound"),
                notify(text, R.string.template_weekday_alarm_title, R.string.template_weekday_alarm_text),
            )
        },
        MacroTemplate(
            R.string.template_dim_evening,
            R.string.template_dim_evening_desc,
            triggers = listOf(TriggerConfig("time", mapOf("time" to "21:00"))),
        ) { listOf(ActionConfig("brightness", mapOf("percent" to "20"))) },
        MacroTemplate(
            R.string.template_status,
            R.string.template_status_desc,
            triggers = listOf(TriggerConfig("interval", mapOf("hours" to "1"))),
        ) {
            val request = mapOf(
                "method" to "POST",
                "url" to "https://example.com/webhook",
                "body" to """{"content": "{json:status}"}""",
            )
            listOf(ActionConfig("read_status", mapOf("name" to "status")), ActionConfig("http_request", request))
        },
    )
}
