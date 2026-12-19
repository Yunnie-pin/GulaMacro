package id.gulamacro.core.model

class MacroGroup(val category: String?, val macros: List<Macro>)

/** Alphabetical, with the macros that have no category last. Spellings that differ only by case are one category. */
fun List<Macro>.byCategory(): List<MacroGroup> =
    groupBy { it.categoryName?.lowercase() }.values
        .map { MacroGroup(it.first().categoryName, it) }
        .sortedWith(compareBy(nullsLast(String.CASE_INSENSITIVE_ORDER)) { it.category })

fun List<Macro>.categories(): List<String> = byCategory().mapNotNull { it.category }

/** The category meant by [typed]: the one in use with that name, or a new one; null when nothing was typed. */
fun List<String>.categoryNamed(typed: String): String? {
    val name = typed.trim().ifEmpty { return null }
    return firstOrNull { it.equals(name, ignoreCase = true) } ?: name
}

/** Imported and pasted macros may hold any text. */
val Macro.categoryName: String? get() = category?.trim()?.ifEmpty { null }
