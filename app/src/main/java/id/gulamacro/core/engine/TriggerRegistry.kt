package id.gulamacro.core.engine

import id.gulamacro.core.model.Macro
import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.core.plugin.TriggerProvider

/** Keeps only the trigger providers that enabled macros actually use running. */
class TriggerRegistry(
    private val providers: Map<String, TriggerProvider>,
    private val onFire: (TriggerConfig, Map<String, String>) -> Unit,
) {
    private val active = mutableMapOf<String, Set<TriggerConfig>>()

    val needsForegroundService: Boolean
        @Synchronized get() = active.keys.any { providers.getValue(it).needsForegroundService }

    @Synchronized
    fun sync(macros: List<Macro>) {
        val needed = macros
            .filter { it.enabled }
            .flatMap { it.triggers }
            .filter { it.type in providers }
            .groupBy({ it.type }, { it })
            .mapValues { (_, configs) -> configs.toSet() }

        (active.keys - needed.keys).forEach { type ->
            providers.getValue(type).stop()
            active.remove(type)
        }

        needed.forEach { (type, configs) ->
            if (active[type] == configs) return@forEach
            val provider = providers.getValue(type)
            if (type in active) provider.stop()
            provider.start(configs, onFire)
            active[type] = configs
        }
    }

    /** Starts the running providers afresh, for those that could not listen before a permission was granted. */
    @Synchronized
    fun restart() = active.forEach { (type, configs) ->
        val provider = providers.getValue(type)
        provider.stop()
        provider.start(configs, onFire)
    }
}
