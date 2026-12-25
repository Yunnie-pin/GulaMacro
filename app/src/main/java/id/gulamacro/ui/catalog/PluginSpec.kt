package id.gulamacro.ui.catalog

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import id.gulamacro.R
import id.gulamacro.core.plugin.days
import id.gulamacro.core.plugin.requirePairs
import id.gulamacro.core.plugin.requirePlace
import id.gulamacro.core.plugin.requireTime
import id.gulamacro.core.plugin.requireVariableName

enum class PluginKind { TRIGGER, CONSTRAINT, ACTION }

/** Sections of the list a plugin is picked from. */
enum class PluginGroup(@StringRes val title: Int) {
    LOGIC(R.string.group_logic),
    ALERTS(R.string.group_alerts),
    APPS(R.string.group_apps),
    PHONE(R.string.group_phone),
    CONNECTIONS(R.string.group_connections),
}

/** A special permission the user grants in system settings. */
enum class Requirement(@StringRes val title: Int, @StringRes val description: Int) {
    NOTIFICATIONS(R.string.req_notifications, R.string.req_notifications_desc),
    EXACT_ALARM(R.string.req_exact_alarm, R.string.req_exact_alarm_desc),
    DO_NOT_DISTURB(R.string.req_dnd, R.string.req_dnd_desc),
    OVERLAY(R.string.req_overlay, R.string.req_overlay_desc),
    BACKGROUND_WINDOWS(R.string.req_background_windows, R.string.req_background_windows_desc),
    WRITE_SETTINGS(R.string.req_write_settings, R.string.req_write_settings_desc),
    NOTIFICATION_ACCESS(R.string.req_notification_access, R.string.req_notification_access_desc),
    ACCESSIBILITY(R.string.req_accessibility, R.string.req_accessibility_desc),
    LOCATION(R.string.req_location, R.string.req_location_desc),
    BLUETOOTH(R.string.req_bluetooth, R.string.req_bluetooth_desc),
    BATTERY_OPTIMIZATION(R.string.req_battery, R.string.req_battery_desc),
}

data class Choice(val value: String, @StringRes val label: Int)

/** One editable param of a plugin config. Blank values are valid only for optional fields. */
sealed interface Field {
    val key: String
    val label: Int
    val optional: Boolean

    fun isValid(value: String?): Boolean = if (value.isNullOrBlank()) optional else isValidValue(value)

    fun isValidValue(value: String): Boolean

    /** Whether the value may say where the user is, what they own or how to reach their services. */
    val isPrivate: Boolean get() = false

    data class Text(
        override val key: String,
        @StringRes override val label: Int,
        override val optional: Boolean = false,
        val multiline: Boolean = false,
        /** How an inserted value is made safe for this text, such as "url" for "{url:name}". */
        val escape: String? = null,
        /** How summaries show the value, when the value alone would mislead. */
        @StringRes val summary: Int? = null,
    ) : Field {
        override val isPrivate get() = escape != null
        override fun isValidValue(value: String) = true
    }

    /** One name and value per line. */
    data class Pairs(override val key: String, @StringRes override val label: Int, val separator: Char) : Field {
        override val optional = true
        override val isPrivate = true
        override fun isValidValue(value: String) = parses { mapOf(key to value).requirePairs(key, separator) }
    }

    /** The name of a global variable, existing or new. */
    data class Variable(
        override val key: String,
        @StringRes override val label: Int,
        override val optional: Boolean = false,
    ) : Field {
        override fun isValidValue(value: String) = parses { mapOf(key to value).requireVariableName(key) }
    }

    data class Number(override val key: String, @StringRes override val label: Int, val range: IntRange) : Field {
        override val optional = false
        override fun isValidValue(value: String) = value.toIntOrNull()?.let { it in range } == true
    }

    /** A length of time, stored in milliseconds but typed in a unit of choice. */
    data class Duration(override val key: String, @StringRes override val label: Int, val range: IntRange) : Field {
        override val optional = false
        override fun isValidValue(value: String) = value.toIntOrNull()?.let { it in range } == true
    }

    data class Options(override val key: String, @StringRes override val label: Int, val choices: List<Choice>) : Field {
        override val optional = false
        override fun isValidValue(value: String) = choices.any { it.value == value }
    }

    /** An installed app, stored as its package name. */
    data class App(
        override val key: String,
        @StringRes override val label: Int,
        override val optional: Boolean = false,
    ) : Field {
        override fun isValidValue(value: String) = PACKAGE_NAME.matches(value)

        private companion object {
            val PACKAGE_NAME = Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+")
        }
    }

    /** Text the phone can fill in, such as the name of a paired device. */
    data class FromDevice(override val key: String, @StringRes override val label: Int, val source: DeviceValue) : Field {
        override val optional = false
        override val isPrivate = true
        override fun isValidValue(value: String) =
            source != DeviceValue.CURRENT_PLACE || parses { mapOf(key to value).requirePlace(key) }
    }

    data class Time(override val key: String, @StringRes override val label: Int) : Field {
        override val optional = false
        override fun isValidValue(value: String) = parses { mapOf(key to value).requireTime(key) }
    }

    data class Days(override val key: String, @StringRes override val label: Int) : Field {
        override val optional = true
        override fun isValidValue(value: String) = parses { mapOf(key to value).days(key) }
    }
}

private fun parses(block: () -> Unit): Boolean = try {
    block()
    true
} catch (e: IllegalArgumentException) {
    false
}

data class PluginSpec(
    val type: String,
    val kind: PluginKind,
    val group: PluginGroup,
    @DrawableRes val icon: Int,
    @StringRes val name: Int,
    @StringRes val description: Int,
    val fields: List<Field> = emptyList(),
    val requirement: Requirement? = null,
    /** Details a trigger passes on, readable in texts as {trigger.name}. */
    val data: List<String> = emptyList(),
    /** Puts the field values, in order, into words; without it they are listed with commas. */
    @StringRes val summary: Int? = null,
    /** Like [summary], but short enough for the name of a macro. */
    @StringRes val briefSummary: Int? = summary,
) {
    fun isValid(params: Map<String, String>) = fields.all { it.isValid(params[it.key]) }
}
