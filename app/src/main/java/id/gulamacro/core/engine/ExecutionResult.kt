package id.gulamacro.core.engine

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Stable serial names keep stored execution logs readable after classes are renamed.
@Serializable
sealed interface ExecutionResult {
    val macroId: String

    @Serializable
    @SerialName("completed")
    data class Completed(override val macroId: String) : ExecutionResult

    @Serializable
    @SerialName("constraints_not_met")
    data class ConstraintsNotMet(
        override val macroId: String,
        /** Type of the first one that was not met; null in entries from before this was kept. */
        val constraint: String? = null,
    ) : ExecutionResult

    @Serializable
    @SerialName("already_running")
    data class AlreadyRunning(override val macroId: String) : ExecutionResult

    @Serializable
    @SerialName("failed")
    data class Failed(override val macroId: String, val actionType: String, val reason: String) : ExecutionResult

    /** The app was stopped in the middle of the run. Found out at the next start, so the engine never reports it. */
    @Serializable
    @SerialName("interrupted")
    data class Interrupted(override val macroId: String) : ExecutionResult

    /** A set time passed while the phone was off or the app was stopped. Also found out at the next start. */
    @Serializable
    @SerialName("missed")
    data class Missed(override val macroId: String) : ExecutionResult
}
