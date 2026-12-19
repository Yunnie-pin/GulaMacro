package id.gulamacro.core.engine

import id.gulamacro.core.model.ActionConfig
import kotlinx.serialization.Serializable

/** How a run came about and went. Only types are kept: values such as a notification's text are private. */
@Serializable
data class RunDetails(
    /** Null when the user started the run. */
    val trigger: String? = null,
    val durationMillis: Long? = null,
    val steps: List<RunStep> = emptyList(),
)

/** An action that ran; in a failed run, the last one is the one that failed. */
@Serializable
data class RunStep(
    val type: String,
    /** How many "if" blocks it is in. */
    val depth: Int = 0,
    /** Only for "if" actions. */
    val conditionMet: Boolean? = null,
)

fun LastRun.steps(): List<RunStep> = buildList { addSteps(actions, outcomes.iterator(), depth = 0) }

private fun MutableList<RunStep>.addSteps(actions: List<ActionConfig>, outcomes: Iterator<StepOutcome>, depth: Int) {
    for (action in actions) {
        if (!outcomes.hasNext()) return
        val conditionMet = (outcomes.next() as? StepOutcome.Branched)?.conditionMet
        add(RunStep(action.type, depth, conditionMet))
        if (conditionMet != null) addSteps(if (conditionMet) action.then else action.otherwise, outcomes, depth + 1)
    }
}
