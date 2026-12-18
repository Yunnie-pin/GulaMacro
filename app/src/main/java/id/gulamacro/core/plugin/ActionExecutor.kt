package id.gulamacro.core.plugin

import id.gulamacro.core.model.ActionConfig

interface ActionExecutor {
    val type: String

    suspend fun execute(config: ActionConfig)
}
