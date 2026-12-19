package id.gulamacro.data

import java.net.URI
import java.net.URISyntaxException
import kotlinx.serialization.Serializable

/** Ready-made choices. All but Claude understand OpenAI's chat format, as most other services and local servers do. */
@Serializable
enum class AiProvider(val address: String, val website: String, val defaultModel: String = "") {
    CLAUDE("https://api.anthropic.com/v1", "platform.claude.com", ClaudeFormat.DEFAULT_MODEL),
    OPENAI("https://api.openai.com/v1", "platform.openai.com"),
    GEMINI("https://generativelanguage.googleapis.com/v1beta/openai", "aistudio.google.com"),
    DEEPSEEK("https://api.deepseek.com/v1", "platform.deepseek.com"),
    OPENROUTER("https://openrouter.ai/api/v1", "openrouter.ai"),
    CUSTOM("", ""),
    ;

    internal val format: AiFormat get() = if (this == CLAUDE) ClaudeFormat else OpenAiFormat
}

/** Where questions go. The key is kept together with its address, so it can never be sent to another service. */
@Serializable
data class AiConnection(val provider: AiProvider, val address: String, val model: String, val key: String) {

    /** The key is left out, because this text may end up in a log. */
    override fun toString() = "AiConnection($provider, $model)"

    val canListModels get() = isSafeAddress(address) && if (provider == AiProvider.CUSTOM) key.all(::isKeyChar) else looksLikeKey(key)
    val isComplete get() = canListModels && model.isNotBlank()

    companion object {
        // Also keeps out line breaks, which are not allowed in a header.
        private fun isKeyChar(char: Char) = char in '!'..'~'

        private fun looksLikeKey(key: String) = key.isNotEmpty() && key.all(::isKeyChar)

        private val HOME_HOST =
            Regex("""localhost|.+\.local|(127|10)(\.\d+){3}|192\.168(\.\d+){2}|172\.(1[6-9]|2\d|3[01])(\.\d+){2}""")

        /** Plain http would show the key to everyone on the way, so it is only for servers at home. */
        fun isSafeAddress(address: String): Boolean {
            val uri = try {
                URI(address)
            } catch (e: URISyntaxException) {
                return false
            }
            val host = uri.host?.lowercase() ?: return false
            return when (uri.scheme?.lowercase()) {
                "https" -> true
                "http" -> HOME_HOST.matches(host)
                else -> false
            }
        }
    }
}
