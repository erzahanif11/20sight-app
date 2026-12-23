package com.example.a20sight_project.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.a20sight_project.data.TimerSettings
import com.example.a20sight_project.service.TimerSnapshot

@Composable
fun AppNavigation(
    snapshot: TimerSnapshot,
    settings: TimerSettings,
    hasOverlayPermission: Boolean,
    hasNotificationPermission: Boolean,
    isOnboardingCompleted: Boolean,
    onCompleteOnboarding: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onStartService: () -> Unit,
    onStopService: () -> Unit,
    onTogglePauseResume: () -> Unit,
    onResetTimer: () -> Unit,
    onTriggerBreakTest: () -> Unit,
    onUpdateSettings: (TimerSettings) -> Unit,
    totalRestTimeMinutes: Int,
    breaksThisWeek: Int,
    weeklyData: List<Int>,
    weeklyLabels: List<String>,
    dateRangeLabel: String,
    onLanguageChanged: () -> Unit
) {
    val navController = rememberNavController()
    val startDestination = if (isOnboardingCompleted) "dashboard" else "onboarding"

    NavHost(navController = navController, startDestination = startDestination) {
        composable("onboarding") {
            OnboardingScreen(
                settings = settings,
                hasOverlayPermission = hasOverlayPermission,
                hasNotificationPermission = hasNotificationPermission,
                onRequestOverlayPermission = onRequestOverlayPermission,
                onRequestNotificationPermission = onRequestNotificationPermission,
                onUpdateSettings = { newSettings ->
                    val langChanged = newSettings.language != settings.language
                    onUpdateSettings(newSettings)
                    if (langChanged) {
                        onLanguageChanged()
                    }
                },
                onGetStartedClick = {
                    onCompleteOnboarding()
                    navController.navigate("dashboard") {
                        popUpTo("onboarding") { inclusive = true }
                    }
                }
            )
        }

        composable("dashboard") {
            // Dashboard calculations
            val progress = if (settings.workDurationSeconds > 0) {
                snapshot.remainingSeconds.toFloat() / settings.workDurationSeconds.toFloat()
            } else 1f

            val minutes = snapshot.remainingSeconds / 60
            val seconds = snapshot.remainingSeconds % 60
            val timeString = String.format(java.util.Locale.getDefault(), "%02d:%02d", minutes, seconds)
            
            val isRunning = snapshot.isServiceRunning && (snapshot.phase == com.example.a20sight_project.service.TimerPhase.WORKING || snapshot.phase == com.example.a20sight_project.service.TimerPhase.BREAK_WAITING || snapshot.phase == com.example.a20sight_project.service.TimerPhase.BREAK_RUNNING)

            DashboardScreen(
                timeLeftString = timeString,
                progress = progress,
                isRunning = isRunning,
                breaksTakenToday = snapshot.completedBreaksToday,
                dailyGoalBreaks = 12,
                onStartPauseClick = {
                    if (!snapshot.isServiceRunning) {
                        onStartService()
                    } else {
                        onTogglePauseResume()
                    }
                },
                onResetClick = onResetTimer,
                onStopClick = onStopService,
                onBreakNowClick = onTriggerBreakTest,
                onToggleThemeClick = {
                    val nextTheme = if (settings.themeMode == com.example.a20sight_project.data.ThemeMode.DARK) {
                        com.example.a20sight_project.data.ThemeMode.LIGHT
                    } else {
                        com.example.a20sight_project.data.ThemeMode.DARK
                    }
                    onUpdateSettings(settings.copy(themeMode = nextTheme))
                },
                onSettingsClick = {
                    navController.navigate("settings")
                },
                onStatisticsClick = {
                    navController.navigate("statistics")
                }
            )
        }

        composable("settings") {
            SettingsScreen(
                settings = settings,
                hasOverlayPermission = hasOverlayPermission,
                hasNotificationPermission = hasNotificationPermission,
                onRequestOverlayPermission = onRequestOverlayPermission,
                onRequestNotificationPermission = onRequestNotificationPermission,
                onUpdateSettings = { newSettings ->
                    val langChanged = newSettings.language != settings.language
                    onUpdateSettings(newSettings)
                    if (langChanged) {
                        onLanguageChanged()
                    }
                },
                onBackClick = { navController.popBackStack() },
                onBreakNowClick = onTriggerBreakTest,
                onToggleThemeClick = {
                    val nextTheme = if (settings.themeMode == com.example.a20sight_project.data.ThemeMode.DARK) {
                        com.example.a20sight_project.data.ThemeMode.LIGHT
                    } else {
                        com.example.a20sight_project.data.ThemeMode.DARK
                    }
                    onUpdateSettings(settings.copy(themeMode = nextTheme))
                },
                onHomeClick = {
                    navController.navigate("dashboard") {
                        popUpTo("dashboard") { inclusive = true }
                    }
                },
                onStatisticsClick = {
                    navController.navigate("statistics")
                },
                onStopService = onStopService,
                onTriggerBreakTest = onTriggerBreakTest
            )
        }

        composable("statistics") {
            StatisticsScreen(
                totalRestTimeMinutes = totalRestTimeMinutes,
                breaksThisWeek = breaksThisWeek,
                currentStreakDays = 6,
                weeklyData = weeklyData,
                weeklyLabels = weeklyLabels,
                dateRangeLabel = dateRangeLabel,
                onBackClick = { navController.popBackStack() },
                onBreakNowClick = onTriggerBreakTest,
                onToggleThemeClick = {
                    val nextTheme = if (settings.themeMode == com.example.a20sight_project.data.ThemeMode.DARK) {
                        com.example.a20sight_project.data.ThemeMode.LIGHT
                    } else {
                        com.example.a20sight_project.data.ThemeMode.DARK
                    }
                    onUpdateSettings(settings.copy(themeMode = nextTheme))
                },
                onHomeClick = {
                    navController.navigate("dashboard") {
                        popUpTo("dashboard") { inclusive = true }
                    }
                },
                onSettingsClick = {
                    navController.navigate("settings")
                }
            )
        }
    }
}