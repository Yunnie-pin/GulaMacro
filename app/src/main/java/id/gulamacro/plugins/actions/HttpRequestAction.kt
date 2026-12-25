package id.gulamacro.plugins.actions

import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.plugin.ActionExecutor
import id.gulamacro.core.plugin.requireOneOf
import id.gulamacro.core.plugin.requirePairs
import id.gulamacro.core.plugin.requireString
import id.gulamacro.core.plugin.requireVariableName
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import javax.net.ssl.SSLException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Params: method ("GET"/"POST"), url, headers (optional, "Name: value" lines), body (optional, POST only),
 * save_to (optional variable for the start of the answer).
 *
 * Addresses, headers and bodies may hold passwords or private texts, and failures end up in the log. So failures are
 * reported in our own words: the messages of the platform's exceptions can quote any of them.
 *
 * Tries again after each of [retryDelaysMillis], but only when the server cannot have acted on the request yet:
 * otherwise a message could arrive twice.
 */
class HttpRequestAction(
    private val timeoutMillis: Int = 10_000,
    private val retryDelaysMillis: List<Long> = listOf(3_000, 12_000),
    private val saveVariable: (name: String, value: String) -> Unit,
) : ActionExecutor {
    override val type = "http_request"

    override suspend fun execute(config: ActionConfig) {
        val params = config.params
        val method = params.requireOneOf("method", METHODS)
        val url = params.requireString("url").trim()
        require(SCHEME.containsMatchIn(url)) { "The address must start with http:// or https://" }
        val headers = params.requirePairs("headers", ':')
        val saveTo = params["save_to"]?.takeIf { it.isNotBlank() }?.let { params.requireVariableName("save_to") }

        val answer = withContext(Dispatchers.IO) {
            explainFailures {
                withRetries { send(method, url, headers, params["body"].orEmpty(), readAnswer = saveTo != null) }
            }
        }
        check(answer.status in 200..299) { "The server answered ${answer.status}" }
        if (saveTo != null) saveVariable(saveTo, answer.text)
    }

    private suspend fun withRetries(send: () -> Answer): Answer {
        for (wait in retryDelaysMillis) {
            try {
                val answer = send()
                if (answer.status !in TURNED_AWAY) return answer
            } catch (e: NotConnected) {
                // Worth another try, for example while the phone switches from Wi-Fi to mobile data.
            }
            delay(wait)
        }
        return send()
    }

    private fun send(
        method: String,
        url: String,
        headers: List<Pair<String, String>>,
        body: String,
        readAnswer: Boolean,
    ): Answer {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = timeoutMillis
            connection.readTimeout = timeoutMillis
            if (method == "POST") {
                connection.setRequestProperty("Content-Type", contentTypeOf(body))
                // A redirected POST would silently be sent again as a GET without its body.
                connection.instanceFollowRedirects = false
            }
            headers.forEach { (name, value) -> connection.setRequestProperty(name, value) }
            if (method == "POST") {
                val bytes = body.toByteArray()
                connection.doOutput = true
                // Also keeps the platform from sending it twice when a connection breaks.
                connection.setFixedLengthStreamingMode(bytes.size)
                connection.open()
                connection.outputStream.use { it.write(bytes) }
            } else {
                connection.open()
            }
            val status = connection.responseCode
            val text = if (readAnswer && status in 200..299) connection.inputStream.readStart() else ""
            return Answer(status, text)
        } finally {
            connection.disconnect()
        }
    }

    private fun HttpURLConnection.open() = try {
        connect()
    } catch (e: SSLException) {
        throw e
    } catch (e: IOException) {
        throw NotConnected(e)
    }

    /** Nothing was sent. */
    private class NotConnected(override val cause: IOException) : IOException()

    private class Answer(val status: Int, val text: String)

    companion object {
        /** Variables are kept in memory and in one small file. */
        const val MAX_ANSWER_CHARS = 8 * 1024

        /** Too many requests, and service unavailable. */
        private val TURNED_AWAY = setOf(429, 503)

        private val METHODS = setOf("GET", "POST")
        private val SCHEME = Regex("^https?://", RegexOption.IGNORE_CASE)

        private fun contentTypeOf(body: String) = when (body.trimStart().firstOrNull()) {
            '{', '[' -> "application/json; charset=utf-8"
            else -> "application/x-www-form-urlencoded; charset=utf-8"
        }

        private fun InputStream.readStart(): String = reader().use { reader ->
            val buffer = CharArray(MAX_ANSWER_CHARS)
            var length = 0
            while (length < buffer.size) {
                val count = reader.read(buffer, length, buffer.size - length)
                if (count < 0) break
                length += count
            }
            String(buffer, 0, length).trim()
        }

        private inline fun <T> explainFailures(block: () -> T): T = try {
            block()
        } catch (e: IOException) {
            error(describe(if (e is NotConnected) e.cause else e))
        } catch (e: IllegalArgumentException) {
            error("The address or a header is not valid")
        }

        private fun describe(e: IOException) = when (e) {
            is SocketTimeoutException -> "The server did not answer in time"
            is UnknownHostException -> "Server not found, or no internet connection"
            is SSLException -> "No secure connection to the server"
            else -> "Could not reach the server"
        }
    }
}
