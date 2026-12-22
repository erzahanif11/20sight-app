package com.example.a20sight_project.service

import com.example.a20sight_project.data.TimerSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class TimerPhase {
    IDLE,
    WORKING,
    PAUSED_SCREEN_OFF,
    PAUSED_MANUAL,
    BREAK_WAITING,
    BREAK_RUNNING
}

data class TimerSnapshot(
    val phase: TimerPhase = TimerPhase.IDLE,
    val remainingSeconds: Int = TimerSettings.DEFAULT_WORK_SECONDS,
    val totalSeconds: Int = TimerSettings.DEFAULT_WORK_SECONDS,
    val completedBreaksToday: Int = 0,
    val isServiceRunning: Boolean = false,
    val overlayMissingWarning: Boolean = false
) {
    val progress: Float
        get() = if (totalSeconds <= 0) 0f
        else (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
}

object TimerStateHolder {
    private val _state = MutableStateFlow(TimerSnapshot())
    val state: StateFlow<TimerSnapshot> = _state.asStateFlow()

    fun update(snapshot: TimerSnapshot) {
        _state.value = snapshot
    }

    fun updateIdle(workDurationSeconds: Int) {
        _state.value = _state.value.copy(
            phase = TimerPhase.IDLE,
            remainingSeconds = workDurationSeconds,
            totalSeconds = workDurationSeconds,
            isServiceRunning = false,
            overlayMissingWarning = false
        )
    }
}

object TimerMath {
    fun formatMmSs(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return if (hours > 0) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%02d:%02d".format(minutes, seconds)
        }
    }

    fun formatDurationLabel(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val minutes = safe / 60
        val seconds = safe % 60
        return when {
            minutes == 0 -> "$seconds dtk"
            seconds == 0 -> "$minutes mnt"
            else -> "$minutes mnt $seconds dtk"
        }
    }

    /**
     * Returns true if the screen stayed off long enough to count as a natural eye break,
     * meaning the work timer should auto-reset to full duration when the screen turns back on.
     */
    fun shouldResetAfterScreenOff(
        screenOffElapsedMs: Long,
        breakDurationSeconds: Int,
        resetEnabled: Boolean
    ): Boolean {
        if (!resetEnabled) return false
        return screenOffElapsedMs >= breakDurationSeconds.toLong() * 1000L
    }

    /**
     * Calculates remaining seconds after an elapsed period while screen was off during a break.
     */
    fun remainingAfterElapsed(currentRemainingSeconds: Int, elapsedMs: Long): Int {
        val elapsedSeconds = (elapsedMs / 1000L).toInt()
        return (currentRemainingSeconds - elapsedSeconds).coerceAtLeast(0)
    }
}
