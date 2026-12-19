package id.gulamacro.data

import id.gulamacro.core.model.Macro
import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The file users export, share and import. [format] lets a later app version migrate old files. */
@Serializable
private class MacroFile(val format: Int, val macros: List<Macro>)

object MacroTransfer {
    private const val FORMAT = 1
    private val prettyJson = Json(StorageJson) { prettyPrint = true }

    /** Without workspaces, whose ids mean nothing on another phone. */
    fun export(macros: List<Macro>): String =
        prettyJson.encodeToString(MacroFile.serializer(), MacroFile(FORMAT, macros.map { it.copy(workspace = null) }))

    /**
     * Copies ready to add: new IDs so nothing is overwritten, and turned off so nothing runs before the user
     * has reviewed it and granted its permissions. They go into [workspace].
     *
     * @throws IllegalArgumentException when [text] is not an export this version can read.
     */
    fun import(text: String, workspace: String?, newId: () -> String = { UUID.randomUUID().toString() }): List<Macro> {
        val file = StorageJson.decodeFromString(MacroFile.serializer(), text)
        require(file.format == FORMAT) { "Unsupported export format ${file.format}" }
        return file.macros.map { it.copy(id = newId(), enabled = false, workspace = workspace) }
    }
}
