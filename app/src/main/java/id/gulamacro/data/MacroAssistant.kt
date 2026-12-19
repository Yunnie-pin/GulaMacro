package id.gulamacro.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AssistantState {
    data object Idle : AssistantState
    data object Working : AssistantState
    data class Failed(val failure: AssistantFailure) : AssistantState
    data class Done(val answer: String) : AssistantState
}

/**
 * Turns a question into the text of a macro. Lives as long as the app, so a paid answer is not lost when the screen
 * turns or the user looks at something else.
 */
class MacroAssistant(
    private val scope: CoroutineScope,
    private val readConnection: () -> AiConnection?,
    private val askAi: suspend (AiConnection, question: String) -> String,
    /** What is wrong with an answer, in English for the model, or null. */
    private val problemIn: (answer: String) -> String?,
) {
    private val current = MutableStateFlow<AssistantState>(AssistantState.Idle)
    val state: StateFlow<AssistantState> = current.asStateFlow()
    private var job: Job? = null

    fun ask(question: String) {
        job?.cancel()
        current.value = AssistantState.Working
        job = scope.launch {
            val result = try {
                AssistantState.Done(answerTo(question))
            } catch (e: AssistantException) {
                AssistantState.Failed(e.failure)
            }
            ensureActive()
            current.value = result
        }
    }

    /** Stops a running request, and forgets a finished one. */
    fun reset() {
        job?.cancel()
        current.value = AssistantState.Idle
    }

    private suspend fun answerTo(question: String): String {
        val connection = readConnection() ?: throw AssistantException(AssistantFailure.WRONG_KEY)
        val first = askAi(connection, question)
        val problem = problemIn(first) ?: return first
        // Each request costs the user money, so there is only one more.
        val second = askAi(connection, "$question\n\nAn earlier answer was rejected because $problem. Correct it:\n$first")
        if (problemIn(second) != null) throw AssistantException(AssistantFailure.NO_MACRO)
        return second
    }
}
