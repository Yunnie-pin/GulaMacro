package id.gulamacro.core.engine

import id.gulamacro.core.model.ActionConfig

/** How one step of a run ended. */
sealed interface StepOutcome {
    data object Done : StepOutcome

    data class Branched(val conditionMet: Boolean) : StepOutcome

    data class Failed(val reason: String) : StepOutcome
}

/** The latest run of a macro: its [actions] at that time and the [outcomes] of the steps that ran, in order. */
data class LastRun(val actions: List<ActionConfig>, val outcomes: List<StepOutcome> = emptyList())
