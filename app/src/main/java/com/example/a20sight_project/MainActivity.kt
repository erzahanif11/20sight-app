package com.example.a20sight_project

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.example.a20sight_project.data.AppPreferences
import com.example.a20sight_project.data.TimerSettings
import com.example.a20sight_project.service.ScreenTimeService
import com.example.a20sight_project.service.TimerStateHolder
import com.example.a20sight_project.ui.AppNavigation
import com.example.a20sight_project.ui.theme._20Sight_ProjectTheme
import java.util.Locale

class MainActivity : ComponentActivity() {

    private lateinit var prefs: AppPreferences

    private var settingsState by mutableStateOf(TimerSettings())
    private var hasOverlayPermission by mutableStateOf(false)
    private var hasNotificationPermission by mutableStateOf(true)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        refreshPermissions()
    }

    override fun attachBaseContext(newBase: Context) {
        val prefs = AppPreferences(newBase)
        val lang = prefs.loadSettings().language
        val locale = if (lang == "id" || lang == "in") Locale("in", "ID") else Locale("en", "US")
        Locale.setDefault(locale)
        val config = Configuration(newBase.resources.configuration)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            config.setLocales(android.os.LocaleList(locale))
        } else {
            config.setLocale(locale)
        }
        val context = newBase.createConfigurationContext(config)
        super.attachBaseContext(context)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        prefs = AppPreferences(this)
        settingsState = prefs.loadSettings()
        if (!TimerStateHolder.state.value.isServiceRunning) {
            TimerStateHolder.updateIdle(settingsState.workDurationSeconds)
        }
        refreshPermissions()

        setContent {
            val snapshot by TimerStateHolder.state.collectAsState()

            // Recompute stats when UI redraws
            val weeklyData = androidx.compose.runtime.remember { prefs.getWeeklyStatistics() }
            val weeklyLabels = androidx.compose.runtime.remember { prefs.getWeeklyDaysLabels() }
            val breaksThisWeek = androidx.compose.runtime.remember { weeklyData.sum() }
            val totalRestTimeMinutes = androidx.compose.runtime.remember { (breaksThisWeek * settingsState.breakDurationSeconds) / 60 }
            val dateRangeLabel = androidx.compose.runtime.remember {
                if (weeklyLabels.isNotEmpty()) "${weeklyLabels.first()} - ${weeklyLabels.last()}" else ""
            }

            val isDarkTheme = when (settingsState.themeMode) {
                com.example.a20sight_project.data.ThemeMode.LIGHT -> false
                com.example.a20sight_project.data.ThemeMode.DARK -> true
                com.example.a20sight_project.data.ThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
            }

            val currentContext = androidx.compose.ui.platform.LocalContext.current
            val currentConfig = androidx.compose.ui.platform.LocalConfiguration.current
            
            val (localizedContext, localizedConfig) = androidx.compose.runtime.remember(settingsState.language) {
                val lang = settingsState.language
                val locale = if (lang == "id" || lang == "in") Locale("in", "ID") else Locale("en", "US")
                Locale.setDefault(locale)
                val config = Configuration(currentConfig).apply {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        setLocales(android.os.LocaleList(locale))
                    } else {
                        setLocale(locale)
                    }
                }
                @Suppress("DEPRECATION")
                currentContext.resources.updateConfiguration(config, currentContext.resources.displayMetrics)
                Pair(currentContext.createConfigurationContext(config), config)
            }

            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalContext provides localizedContext,
                androidx.compose.ui.platform.LocalConfiguration provides localizedConfig
            ) {
                _20Sight_ProjectTheme(darkTheme = isDarkTheme) {
                    AppNavigation(
                        snapshot = snapshot,
                        settings = settingsState,
                        hasOverlayPermission = hasOverlayPermission,
                        hasNotificationPermission = hasNotificationPermission,
                        isOnboardingCompleted = prefs.isOnboardingCompleted(),
                        onCompleteOnboarding = { prefs.setOnboardingCompleted(true) },
                        onRequestOverlayPermission = ::openOverlayPermissionSettings,
                        onRequestNotificationPermission = ::requestNotificationPermission,
                        onStartService = ::startTrackingService,
                        onStopService = {
                            ScreenTimeService.sendAction(this, ScreenTimeService.ACTION_STOP)
                        },
                        onTogglePauseResume = {
                            ScreenTimeService.sendAction(this, ScreenTimeService.ACTION_PAUSE_RESUME)
                        },
                        onResetTimer = {
                            ScreenTimeService.sendAction(this, ScreenTimeService.ACTION_RESET)
                        },
                        onTriggerBreakTest = {
                            if (Settings.canDrawOverlays(this)) {
                                ScreenTimeService.sendAction(
                                    this,
                                    ScreenTimeService.ACTION_TRIGGER_BREAK
                                )
                            } else {
                                openOverlayPermissionSettings()
                            }
                        },
                        onUpdateSettings = ::updateSettings,
                        totalRestTimeMinutes = totalRestTimeMinutes,
                        breaksThisWeek = breaksThisWeek,
                        weeklyData = weeklyData,
                        weeklyLabels = weeklyLabels,
                        dateRangeLabel = dateRangeLabel,
                        onLanguageChanged = {}
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissions()
        settingsState = prefs.loadSettings()
    }

    private fun refreshPermissions() {
        hasOverlayPermission = Settings.canDrawOverlays(this)
        hasNotificationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            hasNotificationPermission = true
        }
    }

    private fun openOverlayPermissionSettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        runCatching { startActivity(intent) }
    }

    private fun startTrackingService() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        ScreenTimeService.sendAction(this, ScreenTimeService.ACTION_START)
    }

    private fun updateSettings(newSettings: TimerSettings) {
        prefs.saveSettings(newSettings)
        settingsState = newSettings
        if (TimerStateHolder.state.value.isServiceRunning) {
            ScreenTimeService.sendAction(this, ScreenTimeService.ACTION_RELOAD_SETTINGS)
        } else {
            TimerStateHolder.updateIdle(newSettings.workDurationSeconds)
        }
    }
}