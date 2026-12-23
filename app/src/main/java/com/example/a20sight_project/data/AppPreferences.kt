package com.example.a20sight_project.data

import android.content.Context
import android.content.SharedPreferences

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
    val themeMode: ThemeMode = ThemeMode.SYSTEM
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
            themeMode = ThemeMode.valueOf(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name)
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
            .apply()
    }

    fun isServiceEnabled(): Boolean = prefs.getBoolean(KEY_SERVICE_ENABLED, false)

    fun setServiceEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SERVICE_ENABLED, enabled).apply()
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
    }
}
