package id.gulamacro.plugins

import id.gulamacro.core.plugin.requireInt
import id.gulamacro.core.plugin.requireOneOf

/** A "below/above N%" rule shared by the battery trigger and constraint. */
data class PercentThreshold(val above: Boolean, val percent: Int) {

    fun matches(value: Int): Boolean = if (above) value > percent else value < percent

    companion object {
        fun from(params: Map<String, String>) = PercentThreshold(
            above = params.requireOneOf("op", setOf("below", "above")) == "above",
            percent = params.requireInt("percent", 0..100),
        )
    }
}

/** Reports true only when the threshold changes from not matched to matched; the first reading is a baseline. */
class ThresholdCrossing(private val threshold: PercentThreshold) {
    private var lastMatched: Boolean? = null

    fun update(value: Int): Boolean {
        val matched = threshold.matches(value)
        val crossed = lastMatched == false && matched
        lastMatched = matched
        return crossed
    }
}
