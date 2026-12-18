package id.gulamacro.core.model

import kotlinx.serialization.Serializable

@Serializable
data class Macro(
    val id: String,
    val name: String,
    val enabled: Boolean = true,
    val triggers: List<TriggerConfig>,
    val constraints: List<ConstraintConfig> = emptyList(),
    val actions: List<ActionConfig>,
)

@Serializable
data class TriggerConfig(val type: String, val params: Map<String, String> = emptyMap())

@Serializable
data class ConstraintConfig(val type: String, val params: Map<String, String> = emptyMap())

@Serializable
data class ActionConfig(val type: String, val params: Map<String, String> = emptyMap())
