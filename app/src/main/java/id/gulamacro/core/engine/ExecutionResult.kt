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
    data class ConstraintsNotMet(override val macroId: String) : ExecutionResult

    @Serializable
    @SerialName("already_running")
    data class AlreadyRunning(override val macroId: String) : ExecutionResult

    @Serializable
    @SerialName("failed")
    data class Failed(override val macroId: String, val actionType: String, val reason: String) : ExecutionResult
}
