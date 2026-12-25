package id.gulamacro.plugins.actions

import id.gulamacro.core.model.ActionConfig
import java.io.BufferedReader
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class HttpRequestActionTest {

    private class Request(val line: String, val headers: Map<String, String>, val body: String)

    private var server = ServerSocket(0)
    private val address = "http://localhost:${server.localPort}"
    private val requests = CopyOnWriteArrayList<Request>()
    private val saved = mutableMapOf<String, String>()
    private val action = HttpRequestAction(timeoutMillis = 500, retryDelaysMillis = listOf(0, 1_000), saveVariable = saved::set)

    @After
    fun closeServer() = server.close()

    @Test
    fun `GET sends its headers and saves the trimmed answer`() {
        answerWith("200 OK", "on ✓\n")

        run("method" to "GET", "url" to "$address/state?q=a%20b", "headers" to "X-Token: a:b\n\nAccept: text/plain", "save_to" to "lamp")

        assertEquals("GET /state?q=a%20b HTTP/1.1", requests.single().line)
        assertEquals("a:b", requests.single().headers["x-token"])
        assertEquals("text/plain", requests.single().headers["accept"])
        assertEquals(mapOf("lamp" to "on ✓"), saved)
    }

    @Test
    fun `POST sends the body and labels JSON as such`() {
        answerWith("204 No Content")

        run("method" to "POST", "url" to address, "body" to """{"text":"é"}""")

        assertTrue(requests.single().line.startsWith("POST "))
        assertEquals("""{"text":"é"}""", requests.single().body)
        assertEquals("application/json; charset=utf-8", requests.single().headers["content-type"])
        assertEquals(emptyMap<String, String>(), saved)
    }

    @Test
    fun `a typed content type wins`() {
        answerWith("200 OK")

        run("method" to "POST", "url" to address, "body" to "{}", "headers" to "content-type: text/plain")

        assertEquals("text/plain", requests.single().headers["content-type"])
    }

    @Test
    fun `an error answer fails and saves nothing`() {
        answerWith("404 Not Found", "nope")

        assertEquals("The server answered 404", failure("method" to "GET", "url" to address, "save_to" to "x"))
        assertEquals(emptyMap<String, String>(), saved)
    }

    @Test
    fun `a redirected POST fails instead of turning into a GET`() {
        answerWith("302 Found", headers = "Location: $address/other\r\n")

        assertEquals("The server answered 302", failure("method" to "POST", "url" to address, "body" to "a=1"))
        assertEquals(1, requests.size)
    }

    @Test
    fun `keeps only the start of a long answer`() {
        answerWith("200 OK", "x".repeat(HttpRequestAction.MAX_ANSWER_CHARS * 3))

        run("method" to "GET", "url" to address, "save_to" to "x")

        assertEquals(HttpRequestAction.MAX_ANSWER_CHARS, saved.getValue("x").length)
    }

    @Test
    fun `gives up on a silent server`() {
        answerWith(null)

        assertEquals("The server did not answer in time", failure("method" to "GET", "url" to address))
    }

    @Test
    fun `a POST is sent only once when the connection breaks`() {
        answerWith("")

        assertEquals("Could not reach the server", failure("method" to "POST", "url" to address, "body" to "a=1"))
        assertEquals(1, requests.size)
    }

    @Test
    fun `tries again when the server turns the request away`() {
        answerWith("204 No Content", first = listOf("503 Service Unavailable", "429 Too Many Requests"))

        run("method" to "POST", "url" to address, "body" to "a=1")

        assertEquals(listOf("a=1", "a=1", "a=1"), requests.map { it.body })
    }

    @Test
    fun `gives up after the last try`() {
        answerWith("503 Service Unavailable")

        assertEquals("The server answered 503", failure("method" to "GET", "url" to address))
        assertEquals(3, requests.size)
    }

    @Test
    fun `does not repeat a request the server may have acted on`() {
        answerWith("500 Internal Server Error")

        failure("method" to "POST", "url" to address, "body" to "a=1")

        assertEquals(1, requests.size)
    }

    @Test
    fun `tries again when there was no connection`() {
        val port = server.localPort
        server.close()
        thread(isDaemon = true) {
            Thread.sleep(200)
            server = ServerSocket(port)
            answerWith("204 No Content")
        }

        run("method" to "POST", "url" to address, "body" to "a=1")

        assertEquals(1, requests.size)
    }

    @Test
    fun `failures never repeat the address or a header, because they are logged`() {
        server.close()
        listOf(
            failure("method" to "GET", "url" to "$address/secret"),
            failure("method" to "GET", "url" to "ftp://secret"),
            failure("method" to "GET", "url" to "http://localhost:secret/"),
            failure("method" to "GET", "url" to address, "headers" to "X-Token: secret\u0000\rsecret"),
            failure("method" to "GET", "url" to address, "headers" to "secret"),
        ).forEach { assertFalse(it, "secret" in it) }
    }

    private fun run(vararg params: Pair<String, String>) =
        runBlocking { action.execute(ActionConfig("http_request", mapOf(*params))) }

    private fun failure(vararg params: Pair<String, String>): String =
        assertThrows(Exception::class.java) { run(*params) }.message.orEmpty()

    /** Answers with [first], then always with [last]; a null status never answers, and an empty one hangs up. */
    private fun answerWith(last: String?, body: String = "", headers: String = "", first: List<String> = emptyList()) {
        val upcoming = ArrayDeque(first)
        thread(isDaemon = true) {
            while (true) {
                val socket = try {
                    server.accept()
                } catch (e: java.io.IOException) {
                    return@thread
                }
                requests += socket.readRequest()
                val status = upcoming.removeFirstOrNull() ?: last
                if (status == null) continue
                if (status.isNotEmpty()) {
                    val bytes = body.toByteArray()
                    val head = "HTTP/1.1 $status\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n$headers\r\n"
                    runCatching { socket.getOutputStream().write(head.toByteArray() + bytes) }
                }
                socket.close()
            }
        }
    }

    private fun Socket.readRequest(): Request {
        val reader: BufferedReader = getInputStream().bufferedReader()
        val line = reader.readLine()
        val headers = generateSequence { reader.readLine().takeIf { it.isNotEmpty() } }
            .associate { it.substringBefore(':').lowercase() to it.substringAfter(':').trim() }
        val length = headers["content-length"]?.toInt() ?: 0
        val body = StringBuilder()
        while (body.toString().toByteArray().size < length) body.append(reader.read().toChar())
        return Request(line, headers, body.toString())
    }
}
