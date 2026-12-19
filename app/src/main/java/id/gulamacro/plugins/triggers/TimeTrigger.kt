package id.gulamacro.plugins.triggers

import id.gulamacro.core.engine.StayAwake
import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.core.plugin.TriggerProvider
import java.time.Duration
import java.time.LocalDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Fires at the times [nextTime] works out from the params of a config.
 *
 * On phones that deliver alarms late, the alarm comes [earlyBy] before the time and the rest is waited out awake.
 */
class TimeTrigger(
    override val type: String,
    /** Throws IllegalArgumentException for params that are not valid. */
    private val nextTime: (after: LocalDateTime, params: Map<String, String>) -> LocalDateTime,
    private val scope: CoroutineScope,
    private val awake: StayAwake,
    private val onWaiting: (Boolean) -> Unit,
    private val earlyBy: Duration,
    private val setAlarm: (config: TriggerConfig, due: LocalDateTime, wakeAt: LocalDateTime) -> Unit,
    private val cancelAlarm: (TriggerConfig) -> Unit,
    private val now: () -> LocalDateTime = LocalDateTime::now,
) : TriggerProvider {
    override val needsForegroundService = false

    private var configs = emptySet<TriggerConfig>()
    private var onFire: ((TriggerConfig, Map<String, String>) -> Unit)? = null
    private val waits = mutableMapOf<TriggerConfig, Job>()
    private val lastFired = mutableMapOf<TriggerConfig, LocalDateTime>()

    @Synchronized
    override fun start(configs: Set<TriggerConfig>, onFire: (TriggerConfig, Map<String, String>) -> Unit) {
        this.configs = configs
        this.onFire = onFire
        configs.forEach { schedule(it, after = now()) }
    }

    @Synchronized
    override fun stop() {
        configs.forEach(cancelAlarm)
        waits.values.forEach { it.cancel() }
        waits.clear()
        configs = emptySet()
        onFire = null
    }

    /** [due] is the time the alarm was set for, which may still be ahead. */
    @Synchronized
    fun onAlarm(config: TriggerConfig, due: LocalDateTime) {
        if (config !in configs) return
        if (now() < due) arm(config, due) else fire(config, due)
    }

    // Both the wait and its backup alarm may end up here for the same time.
    @Synchronized
    private fun fire(config: TriggerConfig, due: LocalDateTime) {
        if (config !in configs || lastFired.put(config, due) == due) return
        waits.remove(config)?.cancel()
        schedule(config, after = maxOf(now(), due))
        onFire?.invoke(config, emptyMap())
    }

    private fun schedule(config: TriggerConfig, after: LocalDateTime) {
        val due = try {
            nextTime(after, config.params)
        } catch (e: IllegalArgumentException) {
            return
        }
        arm(config, due)
    }

    private fun arm(config: TriggerConfig, due: LocalDateTime) {
        val early = due - earlyBy
        if (early > now()) {
            setAlarm(config, due, early)
        } else {
            // A backup in case the process dies during the wait.
            setAlarm(config, due, due)
            waitAwake(config, due)
        }
    }

    private fun waitAwake(config: TriggerConfig, due: LocalDateTime) {
        waits.remove(config)?.cancel()
        // Before this returns: the alarm only keeps the phone awake until then.
        awake.hold()
        val wait = scope.launch {
            onWaiting(true)
            try {
                while (now() < due) delay(Duration.between(now(), due).toMillis() + 1)
                fire(config, due)
            } finally {
                onWaiting(false)
            }
        }
        wait.invokeOnCompletion { awake.release() }
        waits[config] = wait
    }
}
