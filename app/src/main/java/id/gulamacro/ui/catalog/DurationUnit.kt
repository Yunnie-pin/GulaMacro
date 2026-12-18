package id.gulamacro.ui.catalog

import androidx.annotation.StringRes
import id.gulamacro.R

/** How a time in milliseconds is shown and typed. */
enum class DurationUnit(val millis: Long, @StringRes val label: Int) {
    MILLISECONDS(1, R.string.unit_milliseconds),
    SECONDS(1_000, R.string.unit_seconds),
    MINUTES(60_000, R.string.unit_minutes),
    ;

    companion object {
        /** The largest unit that shows [millis] as a whole number. */
        fun of(millis: Long): DurationUnit = entries.last { millis % it.millis == 0L }
    }
}
