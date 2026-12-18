package id.gulamacro.plugins.constraints

import id.gulamacro.core.model.ConstraintConfig
import id.gulamacro.core.plugin.ConstraintChecker
import id.gulamacro.core.plugin.days
import java.time.DayOfWeek
import java.time.LocalDate

/** Params: days ("MON,TUE,..."). */
class DayOfWeekConstraint(private val today: () -> DayOfWeek = { LocalDate.now().dayOfWeek }) : ConstraintChecker {
    override val type = "day_of_week"

    override fun isSatisfied(config: ConstraintConfig) = today() in config.params.days()
}
