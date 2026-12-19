package id.gulamacro.core.model

import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
data class Macro(
    val id: String,
    val name: String,
    val enabled: Boolean = true,
    val triggers: List<TriggerConfig>,
    val constraints: List<ConstraintConfig> = emptyList(),
    val actions: List<ActionConfig>,
    val category: String? = null,
    val tags: List<String> = emptyList(),
    /** Id of the workspace; null for Main. */
    val workspace: String? = null,
)

@Serializable
data class TriggerConfig(val type: String, val params: Map<String, String> = emptyMap())

@Serializable
data class ConstraintConfig(val type: String, val params: Map<String, String> = emptyMap())

/** An [IF] action runs [then] when [condition] holds and [otherwise] when it does not; other types use only [params]. */
@Serializable
data class ActionConfig(
    val type: String,
    val params: Map<String, String> = emptyMap(),
    val condition: ConstraintConfig? = null,
    val then: List<ActionConfig> = emptyList(),
    val otherwise: List<ActionConfig> = emptyList(),
) {
    companion object {
        const val IF = "if"
    }
}

/** Another macro with the same contents. It starts turned off, so the two never run for the same event unasked. */
fun Macro.duplicate(name: String) = copy(id = UUID.randomUUID().toString(), name = name, enabled = false)

/** These actions and everything nested inside their branches. */
fun List<ActionConfig>.flattened(): List<ActionConfig> =
    flatMap { listOf(it) + it.then.flattened() + it.otherwise.flattened() }
