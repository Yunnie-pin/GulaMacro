package id.gulamacro.data

import id.gulamacro.core.model.Macro
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/** One macro as text to copy, share in a chat, or write by hand. See docs/MACRO-FORMAT.md. */
object MacroText {
    // Lenient, so a hand-written number does not need quotes.
    private val json = Json(StorageJson) {
        prettyPrint = true
        isLenient = true
    }
    private val backslash = Regex("""\\(["\\/bfnrtu])|\\""")
    private val notShared = setOf("id", "enabled", "workspace")

    fun write(macro: Macro): String {
        val fields = json.encodeToJsonElement(Macro.serializer(), macro).jsonObject.filterKeys { it !in notShared }
        return json.encodeToString(JsonObject.serializer(), JsonObject(fields))
    }

    /**
     * Reads the text of one macro, or an export file holding exactly one. Anything around the outer braces, such as
     * a chat message, is ignored. The result has no id.
     *
     * @throws IllegalArgumentException when there is no readable macro in [text].
     */
    fun read(text: String): Macro {
        require('{' in text && '}' in text) { "No macro found" }
        val outer = parse(text.substring(text.indexOf('{'), text.lastIndexOf('}') + 1)).jsonObject
        val exported = outer["macros"]?.jsonArray
        require(exported == null || exported.size == 1) { "Exactly one macro can be pasted" }
        val macro = exported?.first()?.jsonObject ?: outer
        val fields = macro.filterKeys { it !in notShared } + ("id" to JsonPrimitive(""))
        return json.decodeFromJsonElement(Macro.serializer(), JsonObject(fields))
    }

    private fun parse(text: String): JsonElement = try {
        json.parseToJsonElement(text)
    } catch (e: SerializationException) {
        json.parseToJsonElement(withoutMarkdown(text))
    }

    /** Chat apps may copy an answer as Markdown: a backslash ends each line, and "&#x20;" starts an indented one. */
    private fun withoutMarkdown(text: String) = text
        .replace("&#x20;", " ")
        .replace(backslash) { if (it.groupValues[1].isEmpty()) "" else it.value }
}
