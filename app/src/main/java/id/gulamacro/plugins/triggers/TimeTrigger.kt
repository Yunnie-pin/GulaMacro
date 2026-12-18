package id.gulamacro.plugins.triggers

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.core.plugin.TriggerProvider
import id.gulamacro.core.plugin.days
import id.gulamacro.core.plugin.requireTime
import id.gulamacro.service.AlarmReceiver
import java.time.LocalDateTime
import java.time.ZoneId

/** Params: time ("HH:mm"), days ("MON,TUE,...", optional = every day). */
class TimeTrigger(
    private val context: Context,
    private val now: () -> LocalDateTime = LocalDateTime::now,
) : TriggerProvider {
    override val type = "time"
    override val needsForegroundService = false

    private val alarmManager = context.getSystemService(AlarmManager::class.java)
    private var configs = emptySet<TriggerConfig>()
    private var onFire: ((TriggerConfig, Map<String, String>) -> Unit)? = null

    @Synchronized
    override fun start(configs: Set<TriggerConfig>, onFire: (TriggerConfig, Map<String, String>) -> Unit) {
        this.configs = configs
        this.onFire = onFire
        configs.forEach(::schedule)
    }

    @Synchronized
    override fun stop() {
        configs.forEach { alarmManager.cancel(pendingIntent(it)) }
        configs = emptySet()
        onFire = null
    }

    /** Called by [AlarmReceiver]; alarms are one-shot, so the next occurrence is scheduled here. */
    @Synchronized
    fun onAlarm(config: TriggerConfig) {
        if (config !in configs) return
        schedule(config)
        onFire?.invoke(config, emptyMap())
    }

    private fun schedule(config: TriggerConfig) {
        val at = try {
            nextFireTime(now(), config.params.requireTime("time"), config.params.days())
        } catch (e: IllegalArgumentException) {
            return
        }
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val pendingIntent = pendingIntent(config)
        // Without the exact-alarm permission (Android 12+), fall back to an inexact alarm instead of failing.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pendingIntent)
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pendingIntent)
        }
    }

    private fun pendingIntent(config: TriggerConfig): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        AlarmReceiver.intent(context, config),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
