package id.gulamacro.ui.catalog

import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.model.Macro
import id.gulamacro.ui.catalog.PluginKind.ACTION
import id.gulamacro.ui.catalog.PluginKind.CONSTRAINT
import id.gulamacro.ui.catalog.PluginKind.TRIGGER

/** Takes addresses, places, networks and devices out of a macro before an AI sees it, and puts them back afterwards. */
internal class PrivateValues(macro: Macro) {

    private val values = mutableListOf<String>()

    /** The macro with a stand-in such as "PRIVATE1" for each private value. */
    val masked: Macro = macro.copy(category = null, tags = emptyList()).mapParams { kind, type, params ->
        val fields = PluginCatalog.find(kind, type)?.fields
        params.mapValues { (key, value) ->
            val isPrivate = fields?.firstOrNull { it.key == key }?.isPrivate ?: true
            if (isPrivate && value.isNotBlank()) standInFor(value) else value
        }
    }

    fun restore(macro: Macro): Macro = macro.mapParams { _, _, params ->
        params.mapValues { (_, value) ->
            STAND_IN.replace(value) { match -> values.getOrNull(match.groupValues[1].toInt() - 1) ?: match.value }
        }
    }

    /** Any of the private values in [text], replaced by their stand-ins. Longer ones first, as one may contain another. */
    fun hide(text: String): String {
        if (values.isEmpty()) return text
        return Regex(values.sortedByDescending { it.length }.joinToString("|", transform = Regex::escape)).replace(text) { standInFor(it.value) }
    }

    private fun standInFor(value: String): String {
        if (value !in values) values += value
        return "PRIVATE${values.indexOf(value) + 1}"
    }

    private companion object {
        val STAND_IN = Regex("PRIVATE(\\d{1,4})")
    }
}

private fun Macro.mapParams(change: (PluginKind, type: String, Map<String, String>) -> Map<String, String>): Macro {
    fun ActionConfig.mapped(): ActionConfig = copy(
        params = change(ACTION, type, params),
        condition = condition?.let { it.copy(params = change(CONSTRAINT, it.type, it.params)) },
        then = then.map { it.mapped() },
        otherwise = otherwise.map { it.mapped() },
    )
    return copy(
        triggers = triggers.map { it.copy(params = change(TRIGGER, it.type, it.params)) },
        constraints = constraints.map { it.copy(params = change(CONSTRAINT, it.type, it.params)) },
        actions = actions.map { it.mapped() },
    )
}
