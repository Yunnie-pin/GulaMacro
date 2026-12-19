package id.gulamacro.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/** How a service wants to be asked, and how it answers. */
internal interface AiFormat {
    val askPath: String
    val modelsPath: String

    fun headers(key: String): Map<String, String>

    fun question(model: String, text: String): JsonObject

    /** The text of an [answer], or null when the service declined to give one. */
    fun answerIn(answer: JsonObject): String?
}

internal object ClaudeFormat : AiFormat {
    const val DEFAULT_MODEL = "claude-opus-5-5"

    override val askPath = "/messages"
    override val modelsPath = "/models?limit=1000"

    override fun headers(key: String) = mapOf(
        "x-api-key" to key,
        "anthropic-version" to "2026-10-21",
        "anthropic-beta" to "server-side-fallback-2026-07-01",
    )

    override fun question(model: String, text: String) = buildJsonObject {
        put("model", model)
        put("max_tokens", 16_000)
        // Harmless requests are sometimes declined by mistake; another model then answers. Not every model allows this.
        if (model == DEFAULT_MODEL) put("fallbacks", "default")
        putUserMessage(text)
    }

    override fun answerIn(answer: JsonObject): String? {
        if (answer.text("stop_reason") == "refusal") return null
        return answer.objects("content").filter { it.text("type") == "text" }.joinToString("") { it.text("text").orEmpty() }
    }
}

internal object OpenAiFormat : AiFormat {
    override val askPath = "/chat/completions"
    override val modelsPath = "/models"

    // Servers at home often have no key.
    override fun headers(key: String) = if (key.isEmpty()) emptyMap() else mapOf("Authorization" to "Bearer $key")

    override fun question(model: String, text: String) = buildJsonObject {
        put("model", model)
        putUserMessage(text)
    }

    override fun answerIn(answer: JsonObject): String? {
        val choice = answer.objects("choices").firstOrNull() ?: return ""
        val message = choice["message"]?.jsonObject ?: return ""
        if (choice.text("finish_reason") == "content_filter" || message.text("refusal") != null) return null
        return message.text("content").orEmpty()
    }
}

private fun JsonObjectBuilder.putUserMessage(text: String) = putJsonArray("messages") {
    addJsonObject {
        put("role", "user")
        put("content", text)
    }
}

internal fun JsonObject.text(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

internal fun JsonObject.objects(key: String): List<JsonObject> = (this[key] as? JsonArray).orEmpty().map { it.jsonObject }
