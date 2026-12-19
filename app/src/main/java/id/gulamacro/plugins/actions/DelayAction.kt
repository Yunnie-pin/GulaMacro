package id.gulamacro.plugins.actions

import id.gulamacro.core.engine.StayAwake
import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.plugin.ActionExecutor
import id.gulamacro.core.plugin.requireInt
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Params: millis (0 to 1 hour).
 *
 * The clock behind [delay] stands still while the phone sleeps, so the phone must be awake at the end. A long delay lets
 * it sleep until an alarm calls [onAlarm]. MIUI moves alarms set while the screen is off to the next multiple of five
 * minutes, so the alarm comes [AWAKE_MILLIS] early and the rest is waited out awake.
 */
class DelayAction(
    private val awake: StayAwake,
    private val now: () -> Long,
    private val onRunning: (Boolean) -> Unit,
    private val setAlarm: (id: Int, millis: Long) -> Unit,
) : ActionExecutor {
    override val type = "delay"

    private val lastId = AtomicInteger()
    private val waiting = ConcurrentHashMap<Int, CompletableDeferred<Unit>>()

    override suspend fun execute(config: ActionConfig) {
        val millis = config.params.requireInt("millis", 0..MAX_MILLIS).toLong()
        if (millis < REPORT_FROM_MILLIS) return delay(millis)
        onRunning(true)
        try {
            waitAwakeAtTheEnd(millis)
        } finally {
            onRunning(false)
        }
    }

    private suspend fun waitAwakeAtTheEnd(millis: Long) {
        val end = now() + millis
        if (millis > AWAKE_MILLIS) sleepUntilAlarm(millis - AWAKE_MILLIS)
        delay(end - now())
    }

    private suspend fun sleepUntilAlarm(millis: Long) {
        val id = lastId.incrementAndGet()
        val alarm = CompletableDeferred<Unit>()
        waiting[id] = alarm
        setAlarm(id, millis)
        awake.release()
        try {
            // The timeout ends the wait on time if the phone is awake but Android holds the alarm back.
            withTimeoutOrNull(millis) { alarm.await() }
        } finally {
            if (waiting.remove(id) != null) awake.hold()
        }
    }

    fun onAlarm(id: Int) {
        val alarm = waiting.remove(id) ?: return
        awake.hold()
        alarm.complete(Unit)
    }

    private companion object {
        const val REPORT_FROM_MILLIS = 10_000L
        const val AWAKE_MILLIS = 5 * 60_000L
        const val MAX_MILLIS = 60 * 60 * 1000
    }
}
