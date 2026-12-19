package id.gulamacro.plugins.actions

import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.plugin.ActionExecutor
import id.gulamacro.core.plugin.requireVariableName
import id.gulamacro.plugins.PhoneStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Params: name. That variable gets the whole status as text, and one more for each of [PARTS] gets a bare number. */
class ReadStatusAction(
    private val read: () -> PhoneStatus,
    private val describe: (PhoneStatus) -> String,
    private val set: (name: String, value: String) -> Unit,
) : ActionExecutor {
    override val type = "read_status"

    override suspend fun execute(config: ActionConfig) {
        val names = variableNames(config.params.requireVariableName("name"))
        withContext(Dispatchers.IO) {
            val status = read()
            val numbers = listOf(status.ramPercent, status.storageFreeGb, status.batteryPercent, status.batteryCelsius, status.heat)
            names.zip(listOf(describe(status)) + numbers.map { it?.toString().orEmpty() }).forEach { (name, value) -> set(name, value) }
        }
    }

    companion object {
        private val PARTS = listOf("ram", "storage", "battery", "temperature", "heat")

        /** Every variable the action writes when its param is [name]. */
        fun variableNames(name: String): List<String> = listOf(name) + PARTS.map { "${name}_$it" }
    }
}
