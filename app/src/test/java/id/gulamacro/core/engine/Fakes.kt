package id.gulamacro.core.engine

import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.model.ConstraintConfig
import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.core.plugin.ActionExecutor
import id.gulamacro.core.plugin.ConstraintChecker
import id.gulamacro.core.plugin.TriggerProvider

class FakeConstraintChecker(override val type: String, var satisfied: Boolean) : ConstraintChecker {
    override fun isSatisfied(config: ConstraintConfig) = satisfied
}

class FakeActionExecutor(
    override val type: String,
    private val log: MutableList<String>,
    private val block: suspend (ActionConfig) -> Unit = {},
) : ActionExecutor {
    override suspend fun execute(config: ActionConfig) {
        block(config)
        log += type
    }
}

class FakeTriggerProvider(
    override val type: String,
    override val needsForegroundService: Boolean = false,
) : TriggerProvider {
    val calls = mutableListOf<String>()
    var configs: Set<TriggerConfig> = emptySet()
        private set
    private var onFire: ((TriggerConfig, Map<String, String>) -> Unit)? = null

    override fun start(configs: Set<TriggerConfig>, onFire: (TriggerConfig, Map<String, String>) -> Unit) {
        calls += "start"
        this.configs = configs
        this.onFire = onFire
    }

    override fun stop() {
        calls += "stop"
        configs = emptySet()
        onFire = null
    }

    fun fire(config: TriggerConfig, data: Map<String, String> = emptyMap()) = onFire?.invoke(config, data)
}
