package id.gulamacro.data

import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

enum class AssistantFailure { OFFLINE, TIMEOUT, WRONG_KEY, WRONG_MODEL, NO_CREDIT, BUSY, REFUSED, NO_MACRO, OTHER }

/** Only carries a [failure]: messages of the platform or the server could quote the key or the request. */
class AssistantException(val failure: AssistantFailure) : Exception(failure.name)

/** Talks to an AI service over plain HTTPS: the official SDKs are too large for this app, and there is one per service. */
class AiClient(private val connectMillis: Int = 15_000, private val answerMillis: Int = 120_000) {

    /** @throws AssistantException */
    suspend fun ask(connection: AiConnection, question: String): String {
        val format = connection.provider.format
        return send(connection, format.askPath, format.question(connection.model, question)) { answer ->
            format.answerIn(answer) ?: throw AssistantException(AssistantFailure.REFUSED)
        }
    }

    /** @throws AssistantException */
    suspend fun models(connection: AiConnection): List<String> =
        send(connection, connection.provider.format.modelsPath, body = null) { answer ->
            answer.objects("data").mapNotNull { it.text("id") }.map { it.removePrefix("models/") }.sorted()
        }

    private suspend fun <T> send(connection: AiConnection, path: String, body: JsonObject?, read: (JsonObject) -> T): T =
        withContext(Dispatchers.IO) {
            val http = URL(connection.address.trimEnd('/') + path).openConnection() as HttpURLConnection
            connection.provider.format.headers(connection.key).forEach(http::setRequestProperty)
            suspendCancellableCoroutine { continuation ->
                // Closing the connection is the only way to end a blocking read when the user cancels.
                continuation.invokeOnCancellation { http.disconnect() }
                runCatching { http.exchange(body, read) }
                    .fold(continuation::resume, continuation::resumeWithException)
            }
        }

    private fun <T> HttpURLConnection.exchange(body: JsonObject?, read: (JsonObject) -> T): T = try {
        connectTimeout = connectMillis
        readTimeout = answerMillis
        // A redirect must never carry the key to another address.
        instanceFollowRedirects = false
        if (body != null) write(body.toString().toByteArray())
        val status = responseCode
        if (status != HttpURLConnection.HTTP_OK) {
            throw AssistantException(failureOf(status, errorStream?.use { it.reader().readText() }.orEmpty()))
        }
        read(Json.parseToJsonElement(inputStream.use { it.reader().readText() }).jsonObject)
    } catch (e: SocketTimeoutException) {
        throw AssistantException(AssistantFailure.TIMEOUT)
    } catch (e: IOException) {
        throw AssistantException(AssistantFailure.OFFLINE)
    } catch (e: IllegalArgumentException) {
        throw AssistantException(AssistantFailure.OTHER)
    } finally {
        disconnect()
    }

    private fun HttpURLConnection.write(bytes: ByteArray) {
        requestMethod = "POST"
        doOutput = true
        // Also keeps the platform from sending, and billing, the request twice when a connection breaks.
        setFixedLengthStreamingMode(bytes.size)
        setRequestProperty("Content-Type", "application/json")
        outputStream.use { it.write(bytes) }
    }

    /** The services share most status codes, but tell some causes apart only in the text. */
    private fun failureOf(status: Int, body: String) = when {
        status == 402 || "credit balance" in body || "insufficient_quota" in body -> AssistantFailure.NO_CREDIT
        status == 401 || status == 403 || (status == 400 && "api key" in body.lowercase()) -> AssistantFailure.WRONG_KEY
        status == 404 -> AssistantFailure.WRONG_MODEL
        status == 429 || status >= 500 -> AssistantFailure.BUSY
        else -> AssistantFailure.OTHER
    }
}
