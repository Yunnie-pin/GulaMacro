package id.gulamacro.data

import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import kotlin.concurrent.thread
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AiClientTest {

    private val server = ServerSocket(0)
    private val requests = CopyOnWriteArrayList<String>()
    private val client = AiClient(answerMillis = 500)

    @After
    fun closeServer() = server.close()

    private fun connection(provider: AiProvider, key: String = KEY, model: String = "some-model") =
        AiConnection(provider, "http://localhost:${server.localPort}/v1", model, key)

    /** Reads one request, then sends [answer], or nothing when it is null. */
    private fun answerWith(status: String, answer: String?, received: CountDownLatch = CountDownLatch(1)) = thread {
        server.accept().use { socket ->
            val input = socket.getInputStream()
            val head = StringBuilder()
            while (!head.endsWith("\r\n\r\n")) head.append(input.read().toChar())
            val length = Regex("(?i)content-length: (\\d+)").find(head)?.groupValues?.get(1)?.toInt() ?: 0
            requests += head.toString() + String(input.readNBytes(length))
            received.countDown()
            if (answer == null) {
                input.read()
            } else {
                val bytes = answer.toByteArray()
                socket.getOutputStream().write("HTTP/1.1 $status\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n".toByteArray() + bytes)
            }
        }
    }

    private fun ask(connection: AiConnection) = runBlocking { client.ask(connection, QUESTION) }

    private fun sentHead() = requests.single().substringBefore("\r\n\r\n").lowercase()

    private fun sentBody(): JsonObject = Json.parseToJsonElement(requests.single().substringAfter("\r\n\r\n")).jsonObject

    private fun failure(status: String, answer: String?, provider: AiProvider = AiProvider.OPENAI): AssistantFailure {
        answerWith(status, answer)
        val exception = assertThrows(AssistantException::class.java) { ask(connection(provider)) }
        assertFalse(KEY in exception.toString())
        return exception.failure
    }

    @Test
    fun `Claude is asked in its own format`() {
        answerWith(
            "200 OK",
            """{"stop_reason":"end_turn","content":[{"type":"thinking","thinking":"hm"},{"type":"text","text":"{\"a\""},{"type":"text","text":":1}"}]}""",
        )

        assertEquals("""{"a":1}""", ask(connection(AiProvider.CLAUDE, model = ClaudeFormat.DEFAULT_MODEL)))

        assertTrue(sentHead().startsWith("post /v1/messages "))
        assertTrue("x-api-key: $KEY" in sentHead() && "anthropic-version: 2026-10-21" in sentHead())
        assertEquals(QUESTION, sentBody().objects("messages").single().text("content"))
        assertEquals("default", sentBody().text("fallbacks"))
    }

    @Test
    fun `other Claude models are asked without a fallback, which not all of them allow`() {
        answerWith("200 OK", """{"content":[]}""")

        ask(connection(AiProvider.CLAUDE, model = "claude-haiku-5-5"))

        assertEquals(null, sentBody()["fallbacks"])
    }

    @Test
    fun `all others are asked in the format of OpenAI`() {
        answerWith("200 OK", """{"choices":[{"finish_reason":"stop","message":{"role":"assistant","content":"{\"a\":1}","refusal":null}}]}""")

        assertEquals("""{"a":1}""", ask(connection(AiProvider.GEMINI)))

        assertTrue(sentHead().startsWith("post /v1/chat/completions "))
        assertTrue("authorization: bearer $KEY" in sentHead())
        assertEquals("some-model", sentBody().text("model"))
        assertEquals(QUESTION, sentBody().objects("messages").single().text("content"))
    }

    @Test
    fun `a server without a key gets no empty one`() {
        answerWith("200 OK", """{"choices":[]}""")

        ask(connection(AiProvider.CUSTOM, key = ""))

        assertFalse("authorization" in sentHead())
    }

    @Test
    fun `lists the models by name`() {
        answerWith("200 OK", """{"data":[{"id":"models/b"},{"id":"a"}]}""")

        assertEquals(listOf("a", "b"), runBlocking { client.models(connection(AiProvider.GEMINI)) })
        assertTrue(sentHead().startsWith("get /v1/models "))
    }

    @Test
    fun `every kind of failure has its own reason`() {
        assertEquals(AssistantFailure.WRONG_KEY, failure("401 Unauthorized", "{}"))
        assertEquals(AssistantFailure.WRONG_KEY, failure("400 Bad Request", """[{"error":{"message":"Please pass a valid API key"}}]"""))
        assertEquals(AssistantFailure.WRONG_MODEL, failure("404 Not Found", "{}"))
        assertEquals(AssistantFailure.NO_CREDIT, failure("400 Bad Request", """{"error":{"message":"Your credit balance is too low"}}"""))
        assertEquals(AssistantFailure.NO_CREDIT, failure("429 Too Many Requests", """{"error":{"code":"insufficient_quota"}}"""))
        assertEquals(AssistantFailure.BUSY, failure("429 Too Many Requests", "{}"))
        assertEquals(AssistantFailure.OTHER, failure("400 Bad Request", "{}"))
        assertEquals(AssistantFailure.OTHER, failure("200 OK", "<html>"))
        assertEquals(AssistantFailure.OTHER, failure("200 OK", """{"choices":["text"]}"""))
        assertEquals(AssistantFailure.REFUSED, failure("200 OK", """{"stop_reason":"refusal","content":[]}""", AiProvider.CLAUDE))
        assertEquals(AssistantFailure.REFUSED, failure("200 OK", """{"choices":[{"message":{"content":null,"refusal":"No"}}]}"""))
        assertEquals(AssistantFailure.TIMEOUT, failure("", null))
    }

    @Test
    fun `without a connection it says so`() {
        val connection = connection(AiProvider.OPENAI)
        server.close()

        assertEquals(AssistantFailure.OFFLINE, assertThrows(AssistantException::class.java) { ask(connection) }.failure)
    }

    @Test
    fun `cancelling ends the request right away`() = runBlocking {
        val received = CountDownLatch(1)
        answerWith("", null, received)
        val job = launch(Dispatchers.IO) { AiClient(answerMillis = 60_000).ask(connection(AiProvider.OPENAI), QUESTION) }
        received.await()

        withTimeout(5_000) { job.cancelAndJoin() }
    }

    private companion object {
        const val KEY = "sk-test"
        const val QUESTION = "Say \"hi\" ✓"
    }
}
