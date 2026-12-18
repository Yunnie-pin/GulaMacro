package id.gulamacro.core.engine

sealed interface ExecutionResult {
    val macroId: String

    data class Completed(override val macroId: String) : ExecutionResult

    data class ConstraintsNotMet(override val macroId: String) : ExecutionResult

    data class AlreadyRunning(override val macroId: String) : ExecutionResult

    data class Failed(override val macroId: String, val actionType: String, val reason: String) : ExecutionResult
}
