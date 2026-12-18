package id.gulamacro.core.engine

private val PLACEHOLDER = Regex("\\{([^\\{\\}]+)\\}")

/** Replaces each "{name}" with its value; unknown names stay as written, so ordinary text with braces survives. */
fun Map<String, String>.substitute(values: Map<String, String>): Map<String, String> = mapValues { (_, text) ->
    PLACEHOLDER.replace(text) { match -> values[match.groupValues[1].trim()] ?: match.value }
}
