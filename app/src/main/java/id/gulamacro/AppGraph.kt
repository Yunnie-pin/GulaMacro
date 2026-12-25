package id.gulamacro

import android.content.Context
import android.os.SystemClock
import id.gulamacro.core.engine.Automation
import id.gulamacro.core.engine.ConstraintEvaluator
import id.gulamacro.core.engine.ExecutionResult
import id.gulamacro.core.engine.MacroEngine
import id.gulamacro.core.engine.RunDetails
import id.gulamacro.core.engine.TriggerRegistry
import id.gulamacro.data.AiClient
import id.gulamacro.data.AiConnectionStore
import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.data.ExecutionLog
import id.gulamacro.data.HeaderPicture
import id.gulamacro.data.KeystoreCipher
import id.gulamacro.data.LogEntry
import id.gulamacro.data.MacroAssistant
import id.gulamacro.data.MacroRepository
import id.gulamacro.data.QuickRunStore
import id.gulamacro.data.ScheduleWatch
import id.gulamacro.data.SettingsStore
import id.gulamacro.data.VariableStore
import id.gulamacro.data.WorkspaceStore
import id.gulamacro.plugins.BatteryReader
import id.gulamacro.plugins.SystemVibrator
import id.gulamacro.plugins.cpuAwake
import id.gulamacro.plugins.describeStatus
import id.gulamacro.plugins.hasBackgroundLocation
import id.gulamacro.plugins.readPhoneStatus
import id.gulamacro.plugins.actions.BrightnessAction
import id.gulamacro.plugins.actions.DelayAction
import id.gulamacro.plugins.actions.FlashlightAction
import id.gulamacro.plugins.actions.GlobalAction
import id.gulamacro.plugins.actions.HttpRequestAction
import id.gulamacro.plugins.actions.IncrementVariableAction
import id.gulamacro.plugins.actions.LaunchAppAction
import id.gulamacro.plugins.actions.NotifyAction
import id.gulamacro.plugins.actions.PlaySoundAction
import id.gulamacro.plugins.actions.ReadStatusAction
import id.gulamacro.plugins.actions.RingerModeAction
import id.gulamacro.plugins.actions.SendBroadcastAction
import id.gulamacro.plugins.actions.SetVariableAction
import id.gulamacro.plugins.actions.StartActivityAction
import id.gulamacro.plugins.actions.TapTextAction
import id.gulamacro.plugins.actions.VibrateAction
import id.gulamacro.plugins.constraints.BatteryLevelConstraint
import id.gulamacro.plugins.constraints.ChargingStateConstraint
import id.gulamacro.plugins.constraints.DayOfWeekConstraint
import id.gulamacro.plugins.constraints.TimeRangeConstraint
import id.gulamacro.plugins.constraints.VariableConstraint
import id.gulamacro.plugins.triggers.AppOpenedTrigger
import id.gulamacro.plugins.triggers.BatteryLevelTrigger
import id.gulamacro.plugins.triggers.BluetoothDeviceTrigger
import id.gulamacro.plugins.triggers.BootTrigger
import id.gulamacro.plugins.triggers.LocationTrigger
import id.gulamacro.plugins.triggers.NotificationTrigger
import id.gulamacro.plugins.triggers.TimeTrigger
import id.gulamacro.plugins.triggers.nextInterval
import id.gulamacro.plugins.triggers.nextSetTime
import id.gulamacro.plugins.triggers.WifiNetworkTrigger
import id.gulamacro.plugins.triggers.WifiTrigger
import id.gulamacro.plugins.triggers.bluetoothTrigger
import id.gulamacro.plugins.triggers.chargingTrigger
import id.gulamacro.plugins.triggers.screenTrigger
import id.gulamacro.service.AlarmReceiver
import id.gulamacro.service.DelayAlarmReceiver
import id.gulamacro.service.GulaService
import id.gulamacro.service.NodeItem
import id.gulamacro.service.ScreenService
import id.gulamacro.service.publishShortcuts
import id.gulamacro.ui.catalog.OemBrand
import id.gulamacro.ui.catalog.appLabel
import id.gulamacro.ui.catalog.deviceOemBrand
import id.gulamacro.ui.catalog.problemInAnswer
import java.io.File
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/** Manual dependency injection: builds and connects the app's long-lived objects once. */
class AppGraph(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val macroRepository = MacroRepository(File(context.filesDir, "macros.json"))
    val executionLog = ExecutionLog(
        file = File(context.filesDir, "execution-log.json"),
        // A restored backup must not look like a run that was interrupted.
        runningFile = File(context.noBackupFilesDir, "running.json"),
    )
    val quickRunStore = QuickRunStore(File(context.filesDir, "quick-run.json"))
    val variableStore = VariableStore(File(context.filesDir, "variables.json"))
    val workspaceStore = WorkspaceStore(File(context.filesDir, "workspaces.json"))
    val settingsStore = SettingsStore(File(context.filesDir, "settings.json"))

    // Private to this phone: left out of Android's cloud backup.
    val headerPicture = HeaderPicture(File(context.noBackupFilesDir, "header.jpg"))
    val aiConnectionStore = AiConnectionStore(File(context.noBackupFilesDir, "ai-connection"), KeystoreCipher())
    val aiClient = AiClient()
    val macroAssistant = newAssistant(scope, ::problemInAnswer)

    private val awake = cpuAwake(context)

    // One at a time, so that the start of a run is written before its end.
    private val logWriter = Dispatchers.IO.limitedParallelism(1)

    private val scheduleWatch = ScheduleWatch(File(context.noBackupFilesDir, "schedules.json"), onMissed = ::logMissed)

    /** Everything that [AlarmReceiver] wakes up. */
    val timeTriggers = listOf(
        // MIUI moves alarms set while the screen is off to the next multiple of five minutes.
        timeTrigger("time", ::nextSetTime, earlyBy = if (deviceOemBrand == OemBrand.XIAOMI) Duration.ofMinutes(5) else Duration.ZERO),
        // Whole hours are such multiples already.
        timeTrigger("interval", ::nextInterval, earlyBy = Duration.ZERO),
    )

    private fun timeTrigger(
        type: String,
        nextTime: (LocalDateTime, Map<String, String>) -> LocalDateTime,
        earlyBy: Duration,
    ) = TimeTrigger(
        type = type,
        nextTime = nextTime,
        scope = scope,
        awake = awake,
        onWaiting = { automation.onWaiting(it) },
        earlyBy = earlyBy,
        setAlarm = { config, due, wakeAt ->
            scheduleWatch.armed(config, due)
            AlarmReceiver.schedule(context, config, due, wakeAt)
        },
        cancelAlarm = {
            scheduleWatch.cancelled(it)
            AlarmReceiver.cancel(context, it)
        },
    )
    val bootTrigger = BootTrigger()
    val notificationTrigger = NotificationTrigger(SystemClock::elapsedRealtime) { appLabel(context, it) }
    val appOpenedTrigger = AppOpenedTrigger(scope) { appLabel(context, it) }

    /** Set by the service itself while the user allows accessibility access. */
    @Volatile
    var screenService: ScreenService? = null

    private val battery = BatteryReader(context)
    val delayAction = DelayAction(
        awake = awake,
        now = SystemClock::elapsedRealtime,
        onRunning = { automation.onWaiting(it) },
        setAlarm = { id, millis -> DelayAlarmReceiver.schedule(context, id, millis) },
    )

    val engine = MacroEngine(
        scope = scope,
        macros = { macroRepository.macros.value },
        evaluator = ConstraintEvaluator(
            listOf(
                TimeRangeConstraint(),
                DayOfWeekConstraint(),
                BatteryLevelConstraint(battery::level),
                ChargingStateConstraint(battery::isCharging),
                VariableConstraint { variableStore.variables.value },
            ).associateBy { it.type },
        ),
        executors = listOf(
            NotifyAction(context),
            VibrateAction(SystemVibrator(context)::vibrate),
            PlaySoundAction(context),
            RingerModeAction(context),
            LaunchAppAction(context),
            FlashlightAction(context),
            BrightnessAction(context),
            delayAction,
            SetVariableAction(variableStore::set),
            IncrementVariableAction(variableStore::increment),
            ReadStatusAction({ readPhoneStatus(context) }, { describeStatus(context, it) }, variableStore::set),
            HttpRequestAction(saveVariable = variableStore::set),
            SendBroadcastAction(context),
            StartActivityAction(context),
            GlobalAction { requireScreenService().performGlobalAction(it) },
            TapTextAction { requireScreenService().rootInActiveWindow?.let(::NodeItem) },
        ).associateBy { it.type },
        variables = { variableStore.variables.value },
        // Each notification has its own text, so none may be skipped while a macro is busy with another.
        queuedTriggers = setOf(notificationTrigger.type),
        awake = awake,
        now = System::currentTimeMillis,
        onStart = { macroId, trigger -> scope.launch(logWriter) { executionLog.started(macroId, trigger) } },
        onResult = { result, details -> scope.launch(logWriter) { executionLog.append(result, details) } },
    )

    val serviceSwitch = GulaService.newSwitch(context)

    val automation: Automation = Automation(
        registry = TriggerRegistry(
            providers = listOf(
                bootTrigger,
                BatteryLevelTrigger(context),
                chargingTrigger(context),
                screenTrigger(context),
                bluetoothTrigger(context),
                WifiTrigger(context),
                notificationTrigger,
                appOpenedTrigger,
                LocationTrigger(context),
                WifiNetworkTrigger(context),
                BluetoothDeviceTrigger(context),
            ).plus(timeTriggers).associateBy { it.type },
            onFire = engine::onTrigger,
        ),
        hasLocation = context::hasBackgroundLocation,
        setServiceRunning = serviceSwitch::set,
    )

    init {
        // Synchronous first sync: a receiver that started the process (alarm, boot) needs triggers ready right away.
        automation.apply(workspaceStore.workspaces.value.active(macroRepository.macros.value), settingsStore.settings.value.paused)
        combine(macroRepository.macros, workspaceStore.workspaces, settingsStore.settings) { macros, workspaces, settings ->
            automation.apply(workspaces.active(macros), settings.paused)
        }.launchIn(scope)
        combine(quickRunStore.quickRun, macroRepository.macros) { quickRun, macros -> quickRun.shortcutMacros(macros) }
            .distinctUntilChanged()
            .onEach { publishShortcuts(context, it) }
            .launchIn(scope)
    }

    fun newAssistant(scope: CoroutineScope, problemIn: (String) -> String?) =
        MacroAssistant(scope, aiConnectionStore::read, aiClient::ask, problemIn)

    private fun logMissed(config: TriggerConfig, due: LocalDateTime) {
        val time = due.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val missed = workspaceStore.workspaces.value.active(macroRepository.macros.value)
            .filter { it.enabled && config in it.triggers }
            .map { LogEntry(time, ExecutionResult.Missed(it.id), RunDetails(config.type)) }
        scope.launch(logWriter) { executionLog.insert(missed) }
    }

    private fun requireScreenService() = checkNotNull(screenService) { "Accessibility access is required" }
}
