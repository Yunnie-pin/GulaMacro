package id.gulamacro.plugins.constraints

import id.gulamacro.core.model.ConstraintConfig
import id.gulamacro.core.plugin.ConstraintChecker
import id.gulamacro.plugins.PercentThreshold

/** Params: op ("below"/"above"), percent (0-100). */
class BatteryLevelConstraint(private val level: () -> Int) : ConstraintChecker {
    override val type = "battery_level"

    override fun isSatisfied(config: ConstraintConfig) = PercentThreshold.from(config.params).matches(level())
}
