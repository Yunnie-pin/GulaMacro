package id.gulamacro.core.model

/** Spellings that differ only by case are one tag. Imported and pasted macros may hold any text. */
val Macro.tagNames: List<String>
    get() = tags.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }

/** Every tag in use, alphabetical. */
fun List<Macro>.tags(): List<String> =
    flatMap { it.tagNames }.distinctBy { it.lowercase() }.sortedWith(String.CASE_INSENSITIVE_ORDER)

fun List<String>.hasTag(tag: String) = any { it.equals(tag, ignoreCase = true) }

/** Macros with [query] in their name, category or a tag, and with all of [tags]. */
fun List<Macro>.matching(query: String, tags: List<String>): List<Macro> {
    val text = query.trim()
    return filter { macro ->
        val searched = listOfNotNull(macro.name, macro.categoryName) + macro.tagNames
        searched.any { it.contains(text, ignoreCase = true) } && tags.all(macro.tagNames::hasTag)
    }
}
