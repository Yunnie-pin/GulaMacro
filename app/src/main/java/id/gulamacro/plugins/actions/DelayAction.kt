package id.gulamacro.plugins.actions

import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.plugin.ActionExecutor
import id.gulamacro.core.plugin.requireInt
import kotlinx.coroutines.delay

/** Params: millis (0 to 1 hour). */
class DelayAction : ActionExecutor {
    override val type = "delay"

    override suspend fun execute(config: ActionConfig) {
        delay(config.params.requireInt("millis", 0..MAX_MILLIS).toLong())
    }

    private companion object {
        const val MAX_MILLIS = 60 * 60 * 1000
    }
}
