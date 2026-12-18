package id.gulamacro.plugins.constraints

import id.gulamacro.core.model.ConstraintConfig
import id.gulamacro.core.plugin.ConstraintChecker
import id.gulamacro.core.plugin.requireTime
import java.time.LocalTime

/** Params: from, to ("HH:mm"). The range includes "from", excludes "to", and may cross midnight. */
class TimeRangeConstraint(private val now: () -> LocalTime = LocalTime::now) : ConstraintChecker {
    override val type = "time_range"

    override fun isSatisfied(config: ConstraintConfig): Boolean {
        val from = config.params.requireTime("from")
        val to = config.params.requireTime("to")
        val time = now()
        return if (from <= to) time >= from && time < to else time >= from || time < to
    }
}
