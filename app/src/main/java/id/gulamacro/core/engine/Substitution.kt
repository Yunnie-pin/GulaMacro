package id.gulamacro.core.engine

import java.net.URLEncoder
import kotlinx.serialization.json.JsonPrimitive

private val PLACEHOLDER = Regex("\\{([^\\{\\}]+)\\}")

/** "{url:name}" and "{json:name}" insert a value so that it cannot break the address or JSON text around it. */
private val ESCAPES = mapOf<String, (String) -> String>(
    "url" to { URLEncoder.encode(it, "UTF-8").replace("+", "%20") },
    "json" to { JsonPrimitive(it).toString().removeSurrounding("\"") },
)

/** Replaces each "{name}" with its value; unknown names stay as written, so ordinary text with braces survives. */
fun Map<String, String>.substitute(values: Map<String, String>): Map<String, String> = mapValues { (_, text) ->
    PLACEHOLDER.replace(text) { match ->
        val placeholder = match.groupValues[1]
        val escape = ESCAPES[placeholder.substringBefore(':', "").trim()]
        val name = if (escape == null) placeholder else placeholder.substringAfter(':')
        val value = values[name.trim()]
        if (value == null) match.value else escape?.invoke(value) ?: value
    }
}
