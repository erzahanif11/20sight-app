package com.example.a20sight_project.data

import android.content.Context
import android.content.SharedPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

data class TimerSettings(
    val workDurationSeconds: Int = DEFAULT_WORK_SECONDS,
    val breakDurationSeconds: Int = DEFAULT_BREAK_SECONDS,
    val autoStartBreak: Boolean = true,
    val vibrateOnBreakEnd: Boolean = true,
    val resetOnLongScreenOff: Boolean = true,
    val strictMode: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: String = "en",
    val notificationsEnabled: Boolean = true,
    val overlayEnabled: Boolean = true
) {
    companion object {
        const val DEFAULT_WORK_SECONDS = 20 * 60 // 20 menit
        const val DEFAULT_BREAK_SECONDS = 20 // 20 detik
        const val MIN_WORK_SECONDS = 5
        const val MAX_WORK_SECONDS = 120 * 60
        const val MIN_BREAK_SECONDS = 5
        const val MAX_BREAK_SECONDS = 120
    }
}

class AppPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(): TimerSettings {
        return TimerSettings(
            workDurationSeconds = prefs.getInt(KEY_WORK_SECONDS, TimerSettings.DEFAULT_WORK_SECONDS)
                .coerceIn(TimerSettings.MIN_WORK_SECONDS, TimerSettings.MAX_WORK_SECONDS),
            breakDurationSeconds = prefs.getInt(KEY_BREAK_SECONDS, TimerSettings.DEFAULT_BREAK_SECONDS)
                .coerceIn(TimerSettings.MIN_BREAK_SECONDS, TimerSettings.MAX_BREAK_SECONDS),
            autoStartBreak = prefs.getBoolean(KEY_AUTO_START_BREAK, true),
            vibrateOnBreakEnd = prefs.getBoolean(KEY_VIBRATE_ON_END, true),
            resetOnLongScreenOff = prefs.getBoolean(KEY_RESET_ON_SCREEN_OFF, true),
            strictMode = prefs.getBoolean(KEY_STRICT_MODE, false),
            themeMode = ThemeMode.valueOf(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name),
            language = prefs.getString(KEY_LANGUAGE, "en") ?: "en",
            notificationsEnabled = prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true),
            overlayEnabled = prefs.getBoolean(KEY_OVERLAY_ENABLED, true)
        )
    }

    fun saveSettings(settings: TimerSettings) {
        prefs.edit()
            .putInt(
                KEY_WORK_SECONDS,
                settings.workDurationSeconds.coerceIn(
                    TimerSettings.MIN_WORK_SECONDS,
                    TimerSettings.MAX_WORK_SECONDS
                )
            )
            .putInt(
                KEY_BREAK_SECONDS,
                settings.breakDurationSeconds.coerceIn(
                    TimerSettings.MIN_BREAK_SECONDS,
                    TimerSettings.MAX_BREAK_SECONDS
                )
            )
            .putBoolean(KEY_AUTO_START_BREAK, settings.autoStartBreak)
            .putBoolean(KEY_VIBRATE_ON_END, settings.vibrateOnBreakEnd)
            .putBoolean(KEY_RESET_ON_SCREEN_OFF, settings.resetOnLongScreenOff)
            .putBoolean(KEY_STRICT_MODE, settings.strictMode)
            .putString(KEY_THEME_MODE, settings.themeMode.name)
            .putString(KEY_LANGUAGE, settings.language)
            .putBoolean(KEY_NOTIFICATIONS_ENABLED, settings.notificationsEnabled)
            .putBoolean(KEY_OVERLAY_ENABLED, settings.overlayEnabled)
            .commit()
    }

    fun isServiceEnabled(): Boolean = prefs.getBoolean(KEY_SERVICE_ENABLED, false)

    fun setServiceEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SERVICE_ENABLED, enabled).apply()
    }

    fun isOnboardingCompleted(): Boolean = prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)

    fun setOnboardingCompleted(completed: Boolean = true) {
        prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, completed).apply()
    }

    // --- Statistics Storage ---

    private fun getCurrentDateString(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return formatter.format(Date())
    }

    fun incrementBreaksToday() {
        val dateKey = "breaks_${getCurrentDateString()}"
        val currentCount = prefs.getInt(dateKey, 0)
        prefs.edit().putInt(dateKey, currentCount + 1).apply()
    }

    fun getBreaksToday(): Int {
        val dateKey = "breaks_${getCurrentDateString()}"
        return prefs.getInt(dateKey, 0)
    }

    fun getWeeklyStatistics(): List<Int> {
        val calendar = java.util.Calendar.getInstance()
        // Format to get the last 7 days including today
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val weeklyData = mutableListOf<Int>()
        
        // Go back 6 days and count up to today
        calendar.add(java.util.Calendar.DAY_OF_YEAR, -6)
        
        for (i in 0..6) {
            val dateKey = "breaks_${formatter.format(calendar.time)}"
            weeklyData.add(prefs.getInt(dateKey, 0))
            calendar.add(java.util.Calendar.DAY_OF_YEAR, 1)
        }
        return weeklyData
    }

    fun getWeeklyDaysLabels(): List<String> {
        val calendar = java.util.Calendar.getInstance()
        val formatter = SimpleDateFormat("EEE", Locale.getDefault())
        val labels = mutableListOf<String>()
        
        calendar.add(java.util.Calendar.DAY_OF_YEAR, -6)
        for (i in 0..6) {
            labels.add(formatter.format(calendar.time))
            calendar.add(java.util.Calendar.DAY_OF_YEAR, 1)
        }
        return labels
    }

    companion object {
        private const val PREFS_NAME = "twenty_sight_prefs"
        private const val KEY_WORK_SECONDS = "work_seconds"
        private const val KEY_BREAK_SECONDS = "break_seconds"
        private const val KEY_AUTO_START_BREAK = "auto_start_break"
        private const val KEY_VIBRATE_ON_END = "vibrate_on_end"
        private const val KEY_RESET_ON_SCREEN_OFF = "reset_on_screen_off"
        private const val KEY_SERVICE_ENABLED = "service_enabled"
        private const val KEY_STRICT_MODE = "strict_mode"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
        private const val KEY_OVERLAY_ENABLED = "overlay_enabled"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
    }
}
