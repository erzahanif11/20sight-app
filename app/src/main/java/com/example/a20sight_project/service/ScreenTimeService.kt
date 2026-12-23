package com.example.a20sight_project.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.a20sight_project.MainActivity
import com.example.a20sight_project.R
import com.example.a20sight_project.data.AppPreferences
import com.example.a20sight_project.data.TimerSettings
import com.example.a20sight_project.overlay.BreakOverlayManager

class ScreenTimeService : Service() {

    private lateinit var prefs: AppPreferences
    private lateinit var notificationManager: NotificationManager
    private lateinit var powerManager: PowerManager
    private lateinit var overlayManager: BreakOverlayManager

    private val handler = Handler(Looper.getMainLooper())
    private var settings: TimerSettings = TimerSettings()

    private var phase: TimerPhase = TimerPhase.IDLE
    private var remainingSeconds: Int = TimerSettings.DEFAULT_WORK_SECONDS
    private var totalSeconds: Int = TimerSettings.DEFAULT_WORK_SECONDS
    private var completedBreaksToday: Int = 0
    private var overlayMissingWarning: Boolean = false
    private var screenOffAtMs: Long = 0L
    private var isStartedForeground: Boolean = false
    private var receiverRegistered: Boolean = false

    private val tickRunnable = object : Runnable {
        override fun run() {
            onTick()
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> handleScreenOff()
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> handleScreenOn()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = AppPreferences(this)
        settings = prefs.loadSettings()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        overlayManager = BreakOverlayManager(
            context = this,
            onStartBreakClick = { startBreakTimer() },
            onSkipBreakClick = { skipBreakAndReset() }
        )

        createNotificationChannels()
        registerScreenReceiver()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        settings = prefs.loadSettings()
        ensureForeground()

        when (intent?.action) {
            ACTION_START, null -> {
                if (phase == TimerPhase.IDLE) {
                    prefs.setServiceEnabled(true)
                    startWorkCycle()
                } else {
                    publishAndNotify()
                }
            }
            ACTION_STOP -> {
                stopTracking()
                return START_NOT_STICKY
            }
            ACTION_PAUSE_RESUME -> togglePauseResume()
            ACTION_RESET -> startWorkCycle()
            ACTION_TRIGGER_BREAK -> enterBreakPhase()
            ACTION_START_BREAK_TIMER -> startBreakTimer()
            ACTION_SKIP_BREAK -> skipBreakAndReset()
            ACTION_RELOAD_SETTINGS -> reloadSettings()
        }

        return START_STICKY
    }

    override fun onDestroy() {
        cancelTick()
        overlayManager.dismiss()
        if (receiverRegistered) {
            runCatching { unregisterReceiver(screenReceiver) }
            receiverRegistered = false
        }
        if (phase != TimerPhase.IDLE) {
            TimerStateHolder.updateIdle(settings.workDurationSeconds)
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun ensureForeground() {
        if (isStartedForeground) return
        val initialNotification = buildTimerNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                TIMER_NOTIFICATION_ID,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(TIMER_NOTIFICATION_ID, initialNotification)
        }
        isStartedForeground = true
    }

    private fun startWorkCycle() {
        cancelTick()
        overlayManager.dismiss()
        notificationManager.cancel(ALERT_NOTIFICATION_ID)
        overlayMissingWarning = false

        totalSeconds = settings.workDurationSeconds
        remainingSeconds = settings.workDurationSeconds

        if (powerManager.isInteractive) {
            phase = TimerPhase.WORKING
            screenOffAtMs = 0L
            scheduleNextTick()
        } else {
            phase = TimerPhase.PAUSED_SCREEN_OFF
            screenOffAtMs = SystemClock.elapsedRealtime()
        }
        publishAndNotify()
    }

    private fun togglePauseResume() {
        when (phase) {
            TimerPhase.WORKING -> {
                cancelTick()
                phase = TimerPhase.PAUSED_MANUAL
                publishAndNotify()
            }
            TimerPhase.PAUSED_MANUAL -> {
                if (powerManager.isInteractive) {
                    phase = TimerPhase.WORKING
                    scheduleNextTick()
                } else {
                    phase = TimerPhase.PAUSED_SCREEN_OFF
                    screenOffAtMs = SystemClock.elapsedRealtime()
                }
                publishAndNotify()
            }
            TimerPhase.PAUSED_SCREEN_OFF -> {
                phase = TimerPhase.PAUSED_MANUAL
                publishAndNotify()
            }
            TimerPhase.BREAK_WAITING -> startBreakTimer()
            TimerPhase.BREAK_RUNNING -> {
                // Keep break focused unless user explicitly taps Skip
            }
            TimerPhase.IDLE -> startWorkCycle()
        }
    }

    private fun enterBreakPhase() {
        cancelTick()
        totalSeconds = settings.breakDurationSeconds
        remainingSeconds = settings.breakDurationSeconds

        if (settings.autoStartBreak) {
            phase = TimerPhase.BREAK_RUNNING
            val shown = overlayManager.showOrUpdate(
                remainingSeconds = remainingSeconds,
                totalSeconds = totalSeconds,
                waitingToStart = false
            )
            handleOverlayVisibilityResult(shown)
            scheduleNextTick()
        } else {
            phase = TimerPhase.BREAK_WAITING
            val shown = overlayManager.showOrUpdate(
                remainingSeconds = remainingSeconds,
                totalSeconds = totalSeconds,
                waitingToStart = true
            )
            handleOverlayVisibilityResult(shown)
        }
        publishAndNotify()
    }

    private fun startBreakTimer() {
        if (phase != TimerPhase.BREAK_WAITING && phase != TimerPhase.BREAK_RUNNING) return
        phase = TimerPhase.BREAK_RUNNING
        val shown = overlayManager.showOrUpdate(
            remainingSeconds = remainingSeconds,
            totalSeconds = totalSeconds,
            waitingToStart = false
        )
        handleOverlayVisibilityResult(shown)
        cancelTick()
        scheduleNextTick()
        publishAndNotify()
    }

    private fun skipBreakAndReset() {
        startWorkCycle()
    }

    private fun completeBreak(vibrate: Boolean) {
        completedBreaksToday += 1
        prefs.incrementBreaksToday()
        if (vibrate && settings.vibrateOnBreakEnd) {
            performShortVibration()
        }
        startWorkCycle()
    }

    private fun reloadSettings() {
        val newSettings = prefs.loadSettings()
        val workChanged = newSettings.workDurationSeconds != settings.workDurationSeconds
        val breakChanged = newSettings.breakDurationSeconds != settings.breakDurationSeconds
        settings = newSettings

        when (phase) {
            TimerPhase.WORKING, TimerPhase.PAUSED_MANUAL, TimerPhase.PAUSED_SCREEN_OFF -> {
                if (workChanged) {
                    totalSeconds = settings.workDurationSeconds
                    remainingSeconds = settings.workDurationSeconds
                }
            }
            TimerPhase.BREAK_WAITING, TimerPhase.BREAK_RUNNING -> {
                if (breakChanged) {
                    totalSeconds = settings.breakDurationSeconds
                    remainingSeconds = remainingSeconds.coerceAtMost(totalSeconds)
                    overlayManager.showOrUpdate(
                        remainingSeconds = remainingSeconds,
                        totalSeconds = totalSeconds,
                        waitingToStart = phase == TimerPhase.BREAK_WAITING
                    )
                }
            }
            TimerPhase.IDLE -> {
                totalSeconds = settings.workDurationSeconds
                remainingSeconds = settings.workDurationSeconds
            }
        }
        publishAndNotify()
    }

    private fun stopTracking() {
        cancelTick()
        overlayManager.dismiss()
        notificationManager.cancel(ALERT_NOTIFICATION_ID)
        prefs.setServiceEnabled(false)
        phase = TimerPhase.IDLE
        TimerStateHolder.updateIdle(settings.workDurationSeconds)
        isStartedForeground = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun handleScreenOff() {
        if (phase == TimerPhase.IDLE) return
        screenOffAtMs = SystemClock.elapsedRealtime()
        cancelTick()

        if (phase == TimerPhase.WORKING) {
            phase = TimerPhase.PAUSED_SCREEN_OFF
            publishAndNotify()
        }
    }

    private fun handleScreenOn() {
        if (phase == TimerPhase.IDLE) return
        val elapsedMs = if (screenOffAtMs > 0L) {
            (SystemClock.elapsedRealtime() - screenOffAtMs).coerceAtLeast(0L)
        } else {
            0L
        }
        screenOffAtMs = 0L

        when (phase) {
            TimerPhase.PAUSED_SCREEN_OFF -> {
                if (TimerMath.shouldResetAfterScreenOff(
                        screenOffElapsedMs = elapsedMs,
                        breakDurationSeconds = settings.breakDurationSeconds,
                        resetEnabled = settings.resetOnLongScreenOff
                    )
                ) {
                    startWorkCycle()
                } else {
                    phase = TimerPhase.WORKING
                    scheduleNextTick()
                    publishAndNotify()
                }
            }
            TimerPhase.BREAK_RUNNING -> {
                val updated = TimerMath.remainingAfterElapsed(remainingSeconds, elapsedMs)
                if (updated <= 0) {
                    // User rested with screen off long enough — complete silently
                    completeBreak(vibrate = false)
                } else {
                    remainingSeconds = updated
                    val shown = overlayManager.showOrUpdate(
                        remainingSeconds = remainingSeconds,
                        totalSeconds = totalSeconds,
                        waitingToStart = false
                    )
                    handleOverlayVisibilityResult(shown)
                    scheduleNextTick()
                    publishAndNotify()
                }
            }
            TimerPhase.BREAK_WAITING -> {
                if (TimerMath.shouldResetAfterScreenOff(
                        screenOffElapsedMs = elapsedMs,
                        breakDurationSeconds = settings.breakDurationSeconds,
                        resetEnabled = settings.resetOnLongScreenOff
                    )
                ) {
                    completeBreak(vibrate = false)
                } else {
                    val shown = overlayManager.showOrUpdate(
                        remainingSeconds = remainingSeconds,
                        totalSeconds = totalSeconds,
                        waitingToStart = true
                    )
                    handleOverlayVisibilityResult(shown)
                    publishAndNotify()
                }
            }
            TimerPhase.WORKING -> {
                scheduleNextTick()
                publishAndNotify()
            }
            TimerPhase.PAUSED_MANUAL, TimerPhase.IDLE -> Unit
        }
    }

    private fun onTick() {
        when (phase) {
            TimerPhase.WORKING -> {
                if (!powerManager.isInteractive) {
                    handleScreenOff()
                    return
                }
                remainingSeconds = (remainingSeconds - 1).coerceAtLeast(0)
                if (remainingSeconds <= 0) {
                    enterBreakPhase()
                } else {
                    publishAndNotify()
                    scheduleNextTick()
                }
            }
            TimerPhase.BREAK_RUNNING -> {
                remainingSeconds = (remainingSeconds - 1).coerceAtLeast(0)
                if (remainingSeconds <= 0) {
                    completeBreak(vibrate = true)
                } else {
                    val shown = overlayManager.showOrUpdate(
                        remainingSeconds = remainingSeconds,
                        totalSeconds = totalSeconds,
                        waitingToStart = false
                    )
                    handleOverlayVisibilityResult(shown)
                    publishAndNotify()
                    scheduleNextTick()
                }
            }
            else -> Unit
        }
    }

    private fun handleOverlayVisibilityResult(shown: Boolean) {
        if (shown) {
            if (overlayMissingWarning) {
                overlayMissingWarning = false
                notificationManager.cancel(ALERT_NOTIFICATION_ID)
            }
        } else {
            overlayMissingWarning = true
            postOverlayMissingAlert()
        }
    }

    private fun scheduleNextTick() {
        handler.removeCallbacks(tickRunnable)
        handler.postDelayed(tickRunnable, 1000L)
    }

    private fun cancelTick() {
        handler.removeCallbacks(tickRunnable)
    }

    private fun publishAndNotify() {
        TimerStateHolder.update(
            TimerSnapshot(
                phase = phase,
                remainingSeconds = remainingSeconds,
                totalSeconds = totalSeconds,
                completedBreaksToday = completedBreaksToday,
                isServiceRunning = phase != TimerPhase.IDLE,
                overlayMissingWarning = overlayMissingWarning
            )
        )
        notificationManager.notify(TIMER_NOTIFICATION_ID, buildTimerNotification())
    }

    private fun getLocalizedContext(): Context {
        val lang = settings.language
        val locale = if (lang == "id" || lang == "in") java.util.Locale("in", "ID") else java.util.Locale("en", "US")
        java.util.Locale.setDefault(locale)
        val config = android.content.res.Configuration(resources.configuration).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                setLocales(android.os.LocaleList(locale))
            } else {
                setLocale(locale)
            }
        }
        return createConfigurationContext(config)
    }

    private fun buildTimerNotification(): Notification {
        val locCtx = getLocalizedContext()
        val openAppIntent = PendingIntent.getActivity(
            this,
            REQ_OPEN_APP,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val timeText = TimerMath.formatMmSs(remainingSeconds)
        val (title, contentText) = when (phase) {
            TimerPhase.WORKING ->
                locCtx.getString(R.string.notif_working_title, timeText) to locCtx.getString(R.string.notif_working_desc)
            TimerPhase.PAUSED_SCREEN_OFF ->
                locCtx.getString(R.string.notif_paused_off_title, timeText) to locCtx.getString(R.string.notif_paused_off_desc, settings.breakDurationSeconds)
            TimerPhase.PAUSED_MANUAL ->
                locCtx.getString(R.string.notif_paused_manual_title, timeText) to locCtx.getString(R.string.notif_paused_manual_desc)
            TimerPhase.BREAK_WAITING ->
                locCtx.getString(R.string.notif_break_waiting_title, timeText) to locCtx.getString(R.string.notif_break_waiting_desc)
            TimerPhase.BREAK_RUNNING ->
                locCtx.getString(R.string.notif_break_running_title, timeText) to locCtx.getString(R.string.notif_break_running_desc)
            TimerPhase.IDLE ->
                locCtx.getString(R.string.notif_idle_title) to locCtx.getString(R.string.notif_idle_desc)
        }

        val maxProgress = totalSeconds.coerceAtLeast(1)
        val currentProgress = remainingSeconds.coerceIn(0, maxProgress)

        val builder = NotificationCompat.Builder(this, TIMER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_eye_rest)
            .setContentTitle(title)
            .setContentText(contentText)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setProgress(maxProgress, currentProgress, false)

        when (phase) {
            TimerPhase.BREAK_WAITING -> {
                builder.addAction(
                    0,
                    locCtx.getString(R.string.action_start),
                    servicePendingIntent(REQ_START_BREAK, ACTION_START_BREAK_TIMER)
                )
                builder.addAction(
                    0,
                    locCtx.getString(R.string.skip),
                    servicePendingIntent(REQ_SKIP_BREAK, ACTION_SKIP_BREAK)
                )
            }
            TimerPhase.BREAK_RUNNING -> {
                builder.addAction(
                    0,
                    locCtx.getString(R.string.skip),
                    servicePendingIntent(REQ_SKIP_BREAK, ACTION_SKIP_BREAK)
                )
            }
            TimerPhase.WORKING -> {
                builder.addAction(
                    0,
                    locCtx.getString(R.string.pause),
                    servicePendingIntent(REQ_PAUSE_RESUME, ACTION_PAUSE_RESUME)
                )
                builder.addAction(
                    0,
                    locCtx.getString(R.string.reset),
                    servicePendingIntent(REQ_RESET, ACTION_RESET)
                )
                builder.addAction(
                    0,
                    locCtx.getString(R.string.stop),
                    servicePendingIntent(REQ_STOP, ACTION_STOP)
                )
            }
            else -> {
                builder.addAction(
                    0,
                    locCtx.getString(R.string.action_resume),
                    servicePendingIntent(REQ_PAUSE_RESUME, ACTION_PAUSE_RESUME)
                )
                builder.addAction(
                    0,
                    locCtx.getString(R.string.reset),
                    servicePendingIntent(REQ_RESET, ACTION_RESET)
                )
                builder.addAction(
                    0,
                    locCtx.getString(R.string.stop),
                    servicePendingIntent(REQ_STOP, ACTION_STOP)
                )
            }
        }

        return builder.build()
    }

    private fun postOverlayMissingAlert() {
        val locCtx = getLocalizedContext()
        val openAppIntent = PendingIntent.getActivity(
            this,
            REQ_OPEN_APP_ALERT,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, ALERT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_eye_rest)
            .setContentTitle(locCtx.getString(R.string.notif_alert_title))
            .setContentText(locCtx.getString(R.string.notif_alert_desc))
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(0, locCtx.getString(R.string.skip), servicePendingIntent(REQ_SKIP_BREAK_ALERT, ACTION_SKIP_BREAK))
            .build()
        notificationManager.notify(ALERT_NOTIFICATION_ID, notification)
    }

    private fun servicePendingIntent(requestCode: Int, action: String): PendingIntent {
        val intent = Intent(this, ScreenTimeService::class.java).apply { this.action = action }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun performShortVibration() {
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                manager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                val effect = VibrationEffect.createWaveform(longArrayOf(0, 140, 90, 160), -1)
                vibrator.vibrate(effect)
            }
        }
    }

    private fun registerScreenReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        receiverRegistered = true
    }

    private fun createNotificationChannels() {
        val timerChannel = NotificationChannel(
            TIMER_CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_desc)
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
        }

        val alertChannel = NotificationChannel(
            ALERT_CHANNEL_ID,
            getString(R.string.notification_alert_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = getString(R.string.notification_alert_channel_desc)
        }

        notificationManager.createNotificationChannel(timerChannel)
        notificationManager.createNotificationChannel(alertChannel)
    }

    companion object {
        const val ACTION_START = "com.example.a20sight_project.action.START"
        const val ACTION_STOP = "com.example.a20sight_project.action.STOP"
        const val ACTION_PAUSE_RESUME = "com.example.a20sight_project.action.PAUSE_RESUME"
        const val ACTION_RESET = "com.example.a20sight_project.action.RESET"
        const val ACTION_TRIGGER_BREAK = "com.example.a20sight_project.action.TRIGGER_BREAK"
        const val ACTION_START_BREAK_TIMER = "com.example.a20sight_project.action.START_BREAK_TIMER"
        const val ACTION_SKIP_BREAK = "com.example.a20sight_project.action.SKIP_BREAK"
        const val ACTION_RELOAD_SETTINGS = "com.example.a20sight_project.action.RELOAD_SETTINGS"

        private const val TIMER_CHANNEL_ID = "twenty_sight_timer_channel"
        private const val ALERT_CHANNEL_ID = "twenty_sight_alert_channel"
        private const val TIMER_NOTIFICATION_ID = 2020
        private const val ALERT_NOTIFICATION_ID = 2021

        private const val REQ_OPEN_APP = 100
        private const val REQ_OPEN_APP_ALERT = 101
        private const val REQ_PAUSE_RESUME = 102
        private const val REQ_RESET = 103
        private const val REQ_STOP = 104
        private const val REQ_START_BREAK = 105
        private const val REQ_SKIP_BREAK = 106
        private const val REQ_SKIP_BREAK_ALERT = 107

        fun sendAction(context: Context, action: String) {
            val intent = Intent(context, ScreenTimeService::class.java).apply {
                this.action = action
            }
            if (action == ACTION_START || action == ACTION_TRIGGER_BREAK) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
