package id.gulamacro.plugins.actions

import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.plugin.ActionExecutor
import id.gulamacro.core.plugin.requireInt
import id.gulamacro.core.plugin.requireVariableName

/** Params: name, value (optional; missing = empty text). */
class SetVariableAction(private val set: (String, String) -> Unit) : ActionExecutor {
    override val type = "set_variable"

    override suspend fun execute(config: ActionConfig) =
        set(config.params.requireVariableName("name"), config.params["value"].orEmpty())
}

/** Params: name, by (a negative number subtracts). */
class IncrementVariableAction(private val increment: (String, Long) -> Unit) : ActionExecutor {
    override val type = "increment_variable"

    override suspend fun execute(config: ActionConfig) =
        increment(config.params.requireVariableName("name"), config.params.requireInt("by", BY_RANGE).toLong())

    companion object {
        val BY_RANGE = -1_000_000..1_000_000
    }
}
