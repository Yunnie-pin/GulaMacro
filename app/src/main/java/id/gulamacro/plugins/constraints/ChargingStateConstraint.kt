package id.gulamacro.plugins.constraints

import id.gulamacro.core.model.ConstraintConfig
import id.gulamacro.core.plugin.ConstraintChecker
import id.gulamacro.core.plugin.requireOneOf

/** Params: state ("charging"/"discharging"). */
class ChargingStateConstraint(private val isCharging: () -> Boolean) : ConstraintChecker {
    override val type = "charging_state"

    override fun isSatisfied(config: ConstraintConfig): Boolean {
        val wantCharging = config.params.requireOneOf("state", setOf("charging", "discharging")) == "charging"
        return isCharging() == wantCharging
    }
}
