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
import kotlinx.coroutines.withContext

/**
 * Params: method ("GET"/"POST"), url, headers (optional, "Name: value" lines), body (optional, POST only),
 * save_to (optional variable for the start of the answer).
 *
 * Addresses, headers and bodies may hold passwords or private texts, and failures end up in the log. So failures are
 * reported in our own words: the messages of the platform's exceptions can quote any of them.
 */
class HttpRequestAction(
    private val timeoutMillis: Int = 10_000,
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
            explainFailures { send(method, url, headers, params["body"].orEmpty(), readAnswer = saveTo != null) }
        }
        check(answer.status in 200..299) { "The server answered ${answer.status}" }
        if (saveTo != null) saveVariable(saveTo, answer.text)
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
                connection.outputStream.use { it.write(bytes) }
            }
            val status = connection.responseCode
            val text = if (readAnswer && status in 200..299) connection.inputStream.readStart() else ""
            return Answer(status, text)
        } finally {
            connection.disconnect()
        }
    }

    private class Answer(val status: Int, val text: String)

    companion object {
        /** Variables are kept in memory and in one small file. */
        const val MAX_ANSWER_CHARS = 8 * 1024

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

        private fun <T> explainFailures(block: () -> T): T = try {
            block()
        } catch (e: SocketTimeoutException) {
            error("The server did not answer in time")
        } catch (e: UnknownHostException) {
            error("Server not found, or no internet connection")
        } catch (e: SSLException) {
            error("No secure connection to the server")
        } catch (e: IOException) {
            error("Could not reach the server")
        } catch (e: IllegalArgumentException) {
            error("The address or a header is not valid")
        }
    }
}
