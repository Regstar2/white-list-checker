package com.whitelistchecker.service

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.whitelistchecker.MainActivity
import com.whitelistchecker.R
import com.whitelistchecker.WhitelistCheckerApplication
import com.whitelistchecker.domain.checkrun.CheckExecutionResult
import com.whitelistchecker.domain.model.ActiveMonitoringSettings
import com.whitelistchecker.domain.model.ActiveMonitoringState
import com.whitelistchecker.domain.model.AppLanguage
import com.whitelistchecker.domain.model.history.CheckTriggerType
import com.whitelistchecker.domain.notifications.ActiveMonitoringIndicator
import com.whitelistchecker.domain.notifications.LocalNotificationChannelManager
import com.whitelistchecker.domain.notifications.MonitoringMeasurement
import com.whitelistchecker.domain.notifications.monitoringStatusPresentation
import com.whitelistchecker.ui.toDisplayDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

class ActiveMonitoringService : Service() {

    private val appContainer by lazy {
        (application as WhitelistCheckerApplication).appContainer
    }
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val indicator = ActiveMonitoringIndicator()
    private var ready = false
    private var showNetworkStatusIcon = false
    private var notificationLanguage = AppLanguage.SYSTEM
    private var publishedNotification: PublishedNotification? = null

    private data class PublishedNotification(
        val state: ActiveMonitoringState,
        val settings: ActiveMonitoringSettings?,
        val alreadyRunning: Boolean,
    )
    private var checkNowJob: Job? = null
    private var monitoringJob: Job? = null
    private var telegramCommandsJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        running.set(true)
        appContainer.channelManager.ensureChannelsCreated()
        serviceScope.launch {
            appContainer.userSettingsRepository.observeSettings()
                .map { it.showNetworkStatusIcon to it.language }
                .distinctUntilChanged()
                .catch { error -> Log.w(TAG, "Failed to observe monitoring notification preferences", error) }
                .collect { (enabled, language) ->
                    if (showNetworkStatusIcon != enabled || notificationLanguage != language) {
                        showNetworkStatusIcon = enabled
                        notificationLanguage = language
                        // Reuse the last published phase and measurement, never trigger another check.
                        publishedNotification?.let { current ->
                            startForegroundWithState(current.state, current.settings, current.alreadyRunning)
                        }
                    }
                }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopFromUser()
            ACTION_CHECK_NOW -> runCheckNowFromNotification()
            ACTION_START, null -> startMonitoring()
            else -> startMonitoring()
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onTimeout(startId: Int, fgsType: Int) {
        requestStop(
            finalState = ActiveMonitoringState.STOPPED_BY_SYSTEM,
            reason = "Android остановил dataSync foreground service по системному лимиту",
        )
    }

    override fun onDestroy() {
        indicator.stop()
        publishedNotification = null
        running.set(false)
        serviceScope.cancel()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private fun startMonitoring() {
        if (indicator.stopped || monitoringJob?.isActive == true || indicator.isChecking || checkNowJob?.isActive == true) return
        ready = false
        startForegroundWithState(ActiveMonitoringState.STARTING, null)
        monitoringJob = serviceScope.launch {
            val repository = appContainer.activeMonitoringRepository
            var settings: ActiveMonitoringSettings? = null
            try {
                repository.saveState(ActiveMonitoringState.STARTING)
                val backgroundSettings = appContainer.backgroundCheckSettingsRepository.getSettings()
                repository.saveBackgroundWasEnabledBeforeStart(backgroundSettings.enabled)
                if (backgroundSettings.enabled) {
                    appContainer.backgroundCheckScheduler.cancel()
                }
                repository.saveState(ActiveMonitoringState.RUNNING)
                startTelegramCommandsIfNeeded()
                ready = true
                while (!indicator.stopped) {
                    val currentSettings = repository.getSettings()
                    settings = currentSettings
                    if (!runOneCheck(CheckTriggerType.FOREGROUND_INTERVAL, currentSettings)) break
                    delay(currentSettings.normalizedIntervalMinutes * ONE_MINUTE_MS)
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                // Invalidate any competing check before publishing a monitoring error.
                checkNowJob?.cancel()
                indicator.clearAfterError()
                reportError(settings, exception)
            }
        }
    }

    private fun runCheckNowFromNotification() {
        if (indicator.stopped) return
        if (!ready) {
            // A stale notification action must not create a new monitoring session.
            if (monitoringJob?.isActive != true) stopSelf()
            return
        }
        if (indicator.isChecking || checkNowJob?.isActive == true) return
        checkNowJob = serviceScope.launch {
            val settings = try {
                appContainer.activeMonitoringRepository.getSettings()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                if (!indicator.isChecking) {
                    indicator.clearAfterError()
                    reportError(null, exception)
                }
                return@launch
            }
            runOneCheck(CheckTriggerType.FOREGROUND_NOTIFICATION_ACTION, settings)
        }
    }

    private suspend fun runOneCheck(
        triggerType: CheckTriggerType,
        settings: ActiveMonitoringSettings,
    ): Boolean {
        val checkId = indicator.beginCheck() ?: return !indicator.stopped
        val repository = appContainer.activeMonitoringRepository
        try {
            startForegroundWithState(ActiveMonitoringState.CHECKING, settings)
            repository.saveState(ActiveMonitoringState.CHECKING)
            val result = withContext(Dispatchers.Default) {
                appContainer.checkAndNotifyUseCase.tryExecute(
                    triggerType = triggerType,
                    notificationPolicy = settings.notificationPolicy,
                    notifyOnAccessRestored = settings.notifyOnAccessRestored,
                )
            }
            if (indicator.stopped) return false
            when (result) {
                is CheckExecutionResult.Completed -> {
                    val checkResult = result.value.monitorResult.checkResult
                    repository.saveLastCheckAt(checkResult.checkedAtMillis)
                    repository.saveState(ActiveMonitoringState.RUNNING)
                    if (indicator.complete(checkId, MonitoringMeasurement(checkResult.state, checkResult.checkedAtMillis))) {
                        startForegroundWithState(ActiveMonitoringState.RUNNING, settings)
                    }
                }
                is CheckExecutionResult.AlreadyRunning -> {
                    repository.saveState(ActiveMonitoringState.RUNNING)
                    if (indicator.alreadyRunning(checkId)) {
                        startForegroundWithState(ActiveMonitoringState.CHECKING, settings, alreadyRunning = true)
                    }
                }
            }
            return !indicator.stopped
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            if (indicator.fail(checkId)) reportError(settings, exception)
            return false
        }
    }

    private suspend fun reportError(settings: ActiveMonitoringSettings?, exception: Exception) {
        if (indicator.stopped) return
        Log.w(TAG, "Active monitoring failed", exception)
        startForegroundWithState(ActiveMonitoringState.ERROR, settings)
        try {
            appContainer.activeMonitoringRepository.saveState(
                state = ActiveMonitoringState.ERROR,
                error = exception.message ?: exception.javaClass.simpleName,
            )
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (persistenceError: Exception) {
            Log.w(TAG, "Failed to persist monitoring error", persistenceError)
        }
    }

    private fun stopFromUser() {
        requestStop(
            finalState = ActiveMonitoringState.STOPPED,
            reason = "Остановлено пользователем",
        )
    }

    private fun requestStop(finalState: ActiveMonitoringState, reason: String) {
        if (indicator.stopped) return
        indicator.stop()
        publishedNotification = null
        ready = false
        monitoringJob?.cancel()
        checkNowJob?.cancel()
        telegramCommandsJob?.cancel()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        serviceScope.launch {
            try {
                stopMonitoring(finalState, reason)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.w(TAG, "Failed to persist monitoring stop", exception)
            } finally {
                stopSelf()
            }
        }
    }

    private suspend fun stopMonitoring(finalState: ActiveMonitoringState, reason: String) {
        val repository = appContainer.activeMonitoringRepository
        repository.saveState(ActiveMonitoringState.STOPPING)
        val status = repository.getStatus()
        val backgroundSettings = appContainer.backgroundCheckSettingsRepository.getSettings()
        if (status.backgroundWasEnabledBeforeStart && backgroundSettings.enabled) {
            appContainer.backgroundCheckScheduler.reschedule(backgroundSettings)
        }
        repository.saveState(finalState, stopReason = reason)
    }

    private fun startTelegramCommandsIfNeeded() {
        if (telegramCommandsJob?.isActive == true) return
        telegramCommandsJob = serviceScope.launch(Dispatchers.Default) {
            appContainer.telegramCommandListener.runUntilCancelled()
        }
    }

    private fun startForegroundWithState(
        state: ActiveMonitoringState,
        settings: ActiveMonitoringSettings?,
        alreadyRunning: Boolean = false,
    ) {
        // Both lifecycle callbacks and notification updates run on the main dispatcher.
        if (indicator.stopped) return
        val notification = buildNotification(state, settings, alreadyRunning)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                ONGOING_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            startForeground(ONGOING_NOTIFICATION_ID, notification)
        }
        publishedNotification = PublishedNotification(state, settings, alreadyRunning)
    }

    private fun buildNotification(
        state: ActiveMonitoringState,
        settings: ActiveMonitoringSettings?,
        alreadyRunning: Boolean,
    ): android.app.Notification {
        val measurement = indicator.measurement
        val presentation = monitoringStatusPresentation(measurement?.state)
        val textContext = notificationTextContext()
        val status = textContext.getString(presentation.labelRes)
        val phase = monitoringPhaseLabel(textContext, state, alreadyRunning)
        val title = if (state == ActiveMonitoringState.ERROR) phase else status
        val summary = if (state == ActiveMonitoringState.ERROR) status else phase
        val time = measurement?.let {
            textContext.getString(R.string.active_monitoring_notification_last_check, it.checkedAtMillis.toDisplayDateTime())
        }
        val interval = settings?.normalizedIntervalMinutes ?: ActiveMonitoringSettings.DEFAULT_INTERVAL_MINUTES
        val details = listOfNotNull(
            summary,
            time,
            textContext.getString(R.string.active_monitoring_notification_interval, interval),
        ).joinToString("\n")

        val builder = NotificationCompat.Builder(
            this,
            LocalNotificationChannelManager.ACTIVE_MONITORING_CHANNEL_ID,
        )
            .setSmallIcon(presentation.smallIconRes(showNetworkStatusIcon))
            .setLargeIcon(statusDot(presentation.colorRes))
            .setContentTitle(title)
            .setContentText(listOfNotNull(summary, time).joinToString(" · "))
            .setStyle(NotificationCompat.BigTextStyle().bigText(details))
            .setShowWhen(measurement != null)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppPendingIntent())
            .addAction(
                R.drawable.ic_home_sync,
                textContext.getString(R.string.active_monitoring_action_check_now),
                servicePendingIntent(ACTION_CHECK_NOW, REQUEST_CHECK_NOW),
            )
            .addAction(
                R.drawable.ic_home_error,
                textContext.getString(R.string.active_monitoring_action_stop),
                servicePendingIntent(ACTION_STOP, REQUEST_STOP),
            )
        measurement?.let { builder.setWhen(it.checkedAtMillis) }
        return builder.build()
    }

    private fun statusDot(colorRes: Int): Bitmap {
        val size = (48 * resources.displayMetrics.density).roundToInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ContextCompat.getColor(this@ActiveMonitoringService, colorRes)
        }
        Canvas(bitmap).drawCircle(size / 2f, size / 2f, size / 3f, paint)
        return bitmap
    }

    // A Service does not inherit the localized Compose Activity context.
    private fun notificationTextContext(): Context {
        val configuration = Configuration(resources.configuration).apply {
            if (notificationLanguage == AppLanguage.SYSTEM) {
                setLocales(Resources.getSystem().configuration.locales)
            } else {
                setLocale(Locale.forLanguageTag(notificationLanguage.languageTag))
            }
        }
        return createConfigurationContext(configuration)
    }

    private fun monitoringPhaseLabel(context: Context, state: ActiveMonitoringState, alreadyRunning: Boolean): String {
        if (alreadyRunning) return context.getString(R.string.active_monitoring_notification_already_running)
        return context.getString(when (state) {
            ActiveMonitoringState.STARTING -> R.string.active_monitoring_state_starting
            ActiveMonitoringState.RUNNING -> R.string.active_monitoring_state_running
            ActiveMonitoringState.CHECKING -> R.string.active_monitoring_state_checking
            ActiveMonitoringState.STOPPING -> R.string.active_monitoring_state_stopping
            ActiveMonitoringState.STOPPED_BY_SYSTEM -> R.string.active_monitoring_state_stopped_by_system
            ActiveMonitoringState.ERROR -> R.string.active_monitoring_state_error
            ActiveMonitoringState.STOPPED -> R.string.active_monitoring_state_stopped
        })
    }

    private fun openAppPendingIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java)
        return PendingIntent.getActivity(
            this,
            REQUEST_OPEN_APP,
            intent,
            pendingIntentFlags(),
        )
    }

    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, ActiveMonitoringService::class.java).setAction(action)
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            pendingIntentFlags(),
        )
    }

    private fun pendingIntentFlags(): Int {
        return PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    }

    companion object {
        const val ACTION_START = "com.whitelistchecker.active.START"
        const val ACTION_STOP = "com.whitelistchecker.active.STOP"
        const val ACTION_CHECK_NOW = "com.whitelistchecker.active.CHECK_NOW"

        private const val TAG = "ActiveMonitoringService"
        private const val ONGOING_NOTIFICATION_ID = 2001
        private const val REQUEST_OPEN_APP = 2101
        private const val REQUEST_CHECK_NOW = 2102
        private const val REQUEST_STOP = 2103
        private const val ONE_MINUTE_MS = 60_000L
        private val running = AtomicBoolean(false)

        fun isServiceRunning(): Boolean = running.get()

        fun startIntent(context: Context): Intent {
            return Intent(context, ActiveMonitoringService::class.java).setAction(ACTION_START)
        }
    }
}
