package id.gulamacro.data

import id.gulamacro.ui.catalog.problemInAnswer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MacroAssistantTest {

    private val good = """{"name":"Boot","triggers":[{"type":"boot"}],"actions":[{"type":"play_sound"}]}"""
    private val unknown = good.replace("play_sound", "make_coffee")
    private val connection = AiConnection(AiProvider.OPENAI, AiProvider.OPENAI.address, "some-model", "key")
    private val questions = mutableListOf<String>()

    private fun TestScope.assistant(vararg answers: String, connected: Boolean = true) = MacroAssistant(
        scope = backgroundScope,
        readConnection = { if (connected) connection else null },
        askAi = { _, question ->
            questions += question
            answers[questions.lastIndex]
        },
        problemIn = ::problemInAnswer,
    )

    private fun TestScope.resultOf(assistant: MacroAssistant): AssistantState {
        assistant.ask("Do it")
        assertEquals(AssistantState.Working, assistant.state.value)
        runCurrent()
        return assistant.state.value
    }

    @Test
    fun `a good answer is used as it is`() = runTest {
        assertEquals(AssistantState.Done(good), resultOf(assistant(good)))
        assertEquals(listOf("Do it"), questions)
    }

    @Test
    fun `a bad answer is sent back once with its problem`() = runTest {
        assertEquals(AssistantState.Done(good), resultOf(assistant(unknown, good)))
        assertTrue(questions[1].startsWith("Do it") && "\"make_coffee\" is unknown" in questions[1] && unknown in questions[1])
    }

    @Test
    fun `there is no third request`() = runTest {
        assertEquals(AssistantState.Failed(AssistantFailure.NO_MACRO), resultOf(assistant("Sorry", "{cut off")))
        assertEquals(2, questions.size)
    }

    @Test
    fun `nothing is sent without a readable connection`() = runTest {
        assertEquals(AssistantState.Failed(AssistantFailure.WRONG_KEY), resultOf(assistant(good, connected = false)))
        assertTrue(questions.isEmpty())
    }

    @Test
    fun `an answer after cancelling is ignored`() = runTest {
        val answer = CompletableDeferred<String>()
        val assistant = MacroAssistant(backgroundScope, { connection }, { _, _ -> answer.await() }, ::problemInAnswer)
        assistant.ask("Do it")
        runCurrent()

        assistant.reset()
        answer.complete(good)
        runCurrent()

        assertEquals(AssistantState.Idle, assistant.state.value)
    }
}
