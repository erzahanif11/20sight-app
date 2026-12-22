package com.example.a20sight_project.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a20sight_project.R
import com.example.a20sight_project.data.TimerSettings
import com.example.a20sight_project.service.TimerMath
import com.example.a20sight_project.service.TimerPhase
import com.example.a20sight_project.service.TimerSnapshot
import com.example.a20sight_project.ui.theme.SuccessGreen

@Composable
fun MainScreen(
    snapshot: TimerSnapshot,
    settings: TimerSettings,
    hasOverlayPermission: Boolean,
    hasNotificationPermission: Boolean,
    onRequestOverlayPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onStartService: () -> Unit,
    onStopService: () -> Unit,
    onTogglePauseResume: () -> Unit,
    onResetTimer: () -> Unit,
    onTriggerBreakTest: () -> Unit,
    onUpdateSettings: (TimerSettings) -> Unit
) {
    var showWorkDurationDialog by remember { mutableStateOf(false) }
    var showBreakDurationDialog by remember { mutableStateOf(false) }

    val allPermissionsReady = hasOverlayPermission && hasNotificationPermission

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            HeaderSection(snapshot = snapshot)

            if (!allPermissionsReady || snapshot.overlayMissingWarning) {
                PermissionCard(
                    hasOverlayPermission = hasOverlayPermission,
                    hasNotificationPermission = hasNotificationPermission,
                    onRequestOverlayPermission = onRequestOverlayPermission,
                    onRequestNotificationPermission = onRequestNotificationPermission
                )
            }

            HeroTimerCard(
                snapshot = snapshot,
                settings = settings,
                hasOverlayPermission = hasOverlayPermission,
                onStartService = onStartService,
                onStopService = onStopService,
                onTogglePauseResume = onTogglePauseResume,
                onResetTimer = onResetTimer,
                onTriggerBreakTest = onTriggerBreakTest
            )

            SettingsCard(
                settings = settings,
                onUpdateSettings = onUpdateSettings,
                onOpenWorkDurationDialog = { showWorkDurationDialog = true },
                onOpenBreakDurationDialog = { showBreakDurationDialog = true }
            )

            InfoCard()

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showWorkDurationDialog) {
        WorkDurationDialog(
            currentSeconds = settings.workDurationSeconds,
            onDismiss = { showWorkDurationDialog = false },
            onConfirm = { newSeconds ->
                onUpdateSettings(settings.copy(workDurationSeconds = newSeconds))
                showWorkDurationDialog = false
            }
        )
    }

    if (showBreakDurationDialog) {
        BreakDurationDialog(
            currentSeconds = settings.breakDurationSeconds,
            onDismiss = { showBreakDurationDialog = false },
            onConfirm = { newSeconds ->
                onUpdateSettings(settings.copy(breakDurationSeconds = newSeconds))
                showBreakDurationDialog = false
            }
        )
    }
}

@Composable
private fun HeaderSection(snapshot: TimerSnapshot) {
    val (statusText, statusColor) = when (snapshot.phase) {
        TimerPhase.WORKING -> "Aktif" to MaterialTheme.colorScheme.primary
        TimerPhase.PAUSED_SCREEN_OFF -> "Layar mati" to MaterialTheme.colorScheme.secondary
        TimerPhase.PAUSED_MANUAL -> "Dijeda" to MaterialTheme.colorScheme.tertiary
        TimerPhase.BREAK_WAITING, TimerPhase.BREAK_RUNNING ->
            "Istirahat" to MaterialTheme.colorScheme.primary
        TimerPhase.IDLE -> "Nonaktif" to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_eye_rest),
                    contentDescription = "Ikon 20Sight",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "20Sight",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Aturan istirahat mata 20-20-20",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Surface(
            color = statusColor.copy(alpha = 0.14f),
            shape = RoundedCornerShape(50)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = statusColor
                )
            }
        }
    }
}

@Composable
private fun PermissionCard(
    hasOverlayPermission: Boolean,
    hasNotificationPermission: Boolean,
    onRequestOverlayPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Izin Diperlukan",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
            PermissionRow(
                title = "Notifikasi hitung mundur",
                subtitle = "Menampilkan sisa waktu di panel notifikasi.",
                granted = hasNotificationPermission,
                actionLabel = "Izinkan",
                onAction = onRequestNotificationPermission
            )
            HorizontalDivider(
                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.12f)
            )
            PermissionRow(
                title = "Tampil di atas aplikasi lain",
                subtitle = "Mengunci layar istirahat di atas aplikasi apa pun.",
                granted = hasOverlayPermission,
                actionLabel = "Aktifkan",
                onAction = onRequestOverlayPermission
            )
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        if (granted) {
            Surface(
                color = SuccessGreen.copy(alpha = 0.15f),
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = "Aktif",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = SuccessGreen,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        } else {
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary
                )
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

@Composable
private fun HeroTimerCard(
    snapshot: TimerSnapshot,
    settings: TimerSettings,
    hasOverlayPermission: Boolean,
    onStartService: () -> Unit,
    onStopService: () -> Unit,
    onTogglePauseResume: () -> Unit,
    onResetTimer: () -> Unit,
    onTriggerBreakTest: () -> Unit
) {
    val displaySeconds = if (snapshot.isServiceRunning) {
        snapshot.remainingSeconds
    } else {
        settings.workDurationSeconds
    }
    val displayProgress = if (snapshot.isServiceRunning) snapshot.progress else 1f
    val animatedProgress by animateFloatAsState(
        targetValue = displayProgress,
        animationSpec = tween(durationMillis = 350),
        label = "timerProgress"
    )
    val ringColor by animateColorAsState(
        targetValue = when (snapshot.phase) {
            TimerPhase.PAUSED_MANUAL -> MaterialTheme.colorScheme.tertiary
            TimerPhase.IDLE -> MaterialTheme.colorScheme.outline
            else -> MaterialTheme.colorScheme.primary
        },
        label = "ringColor"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    val phaseHint = when (snapshot.phase) {
        TimerPhase.IDLE ->
            "Siap memantau tiap ${TimerMath.formatDurationLabel(settings.workDurationSeconds)} layar aktif"
        TimerPhase.WORKING ->
            "Menghitung selama layar menyala • Cek juga di notifikasi"
        TimerPhase.PAUSED_SCREEN_OFF ->
            "Dijeda karena layar mati"
        TimerPhase.PAUSED_MANUAL ->
            "Timer dijeda sementara"
        TimerPhase.BREAK_WAITING ->
            "Menunggu tombol Mulai pada layar istirahat"
        TimerPhase.BREAK_RUNNING ->
            "Sedang istirahat mata (${settings.breakDurationSeconds} dtk)"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(220.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 14.dp.toPx()
                    val inset = strokeWidth / 2f + 4.dp.toPx()
                    val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                    val topLeft = Offset(inset, inset)

                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    if (animatedProgress > 0.002f) {
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (
                            snapshot.phase == TimerPhase.BREAK_RUNNING ||
                            snapshot.phase == TimerPhase.BREAK_WAITING
                        ) {
                            "${displaySeconds} dtk"
                        } else {
                            TimerMath.formatMmSs(displaySeconds)
                        },
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 46.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (snapshot.isServiceRunning) "sisa waktu" else "durasi layar",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = phaseHint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (snapshot.completedBreaksToday > 0) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "Istirahat selesai sesi ini: ${snapshot.completedBreaksToday}x",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            if (!snapshot.isServiceRunning) {
                Button(
                    onClick = onStartService,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = "Mulai Pantau Layar Aktif",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onTriggerBreakTest,
                    enabled = hasOverlayPermission,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = if (hasOverlayPermission) {
                            "Uji Layar Istirahat Sekarang"
                        } else {
                            "Aktifkan Izin Overlay untuk Uji Layar"
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onTogglePauseResume,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        val label = when (snapshot.phase) {
                            TimerPhase.PAUSED_MANUAL -> "Lanjut"
                            TimerPhase.BREAK_WAITING -> "Mulai"
                            else -> "Jeda"
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    OutlinedButton(
                        onClick = onStopService,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text(
                            text = "Hentikan",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onResetTimer,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Reset")
                    }
                    OutlinedButton(
                        onClick = onTriggerBreakTest,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Uji Overlay")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    settings: TimerSettings,
    onUpdateSettings: (TimerSettings) -> Unit,
    onOpenWorkDurationDialog: () -> Unit,
    onOpenBreakDurationDialog: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Pengaturan Timer",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            // Quick presets
            Text(
                text = "Preset cepat",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PresetChip(
                    label = "Tes (10d / 5d)",
                    selected = settings.workDurationSeconds == 10 && settings.breakDurationSeconds == 5,
                    onClick = {
                        onUpdateSettings(
                            settings.copy(workDurationSeconds = 10, breakDurationSeconds = 5)
                        )
                    }
                )
                PresetChip(
                    label = "15 mnt",
                    selected = settings.workDurationSeconds == 15 * 60 && settings.breakDurationSeconds == 20,
                    onClick = {
                        onUpdateSettings(
                            settings.copy(workDurationSeconds = 15 * 60, breakDurationSeconds = 20)
                        )
                    }
                )
                PresetChip(
                    label = "20 mnt (Default)",
                    selected = settings.workDurationSeconds == 20 * 60 && settings.breakDurationSeconds == 20,
                    onClick = {
                        onUpdateSettings(
                            settings.copy(workDurationSeconds = 20 * 60, breakDurationSeconds = 20)
                        )
                    }
                )
                PresetChip(
                    label = "30 mnt",
                    selected = settings.workDurationSeconds == 30 * 60 && settings.breakDurationSeconds == 20,
                    onClick = {
                        onUpdateSettings(
                            settings.copy(workDurationSeconds = 30 * 60, breakDurationSeconds = 20)
                        )
                    }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

            DurationSettingRow(
                title = "Durasi layar aktif",
                subtitle = "Ketuk untuk ubah menit atau detik",
                valueLabel = TimerMath.formatDurationLabel(settings.workDurationSeconds),
                onClick = onOpenWorkDurationDialog
            )

            DurationSettingRow(
                title = "Durasi istirahat mata",
                subtitle = "Default 20 detik",
                valueLabel = "${settings.breakDurationSeconds} dtk",
                onClick = onOpenBreakDurationDialog
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

            ToggleSettingRow(
                title = "Mulai timer istirahat otomatis",
                subtitle = "Timer langsung jalan begitu layar istirahat muncul",
                checked = settings.autoStartBreak,
                onCheckedChange = { onUpdateSettings(settings.copy(autoStartBreak = it)) }
            )

            ToggleSettingRow(
                title = "Getar singkat saat selesai",
                subtitle = "Penanda lembut saat hitungan istirahat mencapai 0",
                checked = settings.vibrateOnBreakEnd,
                onCheckedChange = { onUpdateSettings(settings.copy(vibrateOnBreakEnd = it)) }
            )

            ToggleSettingRow(
                title = "Reset saat layar mati lama",
                subtitle = "Reset otomatis jika layar mati ≥ ${settings.breakDurationSeconds} dtk",
                checked = settings.resetOnLongScreenOff,
                onCheckedChange = { onUpdateSettings(settings.copy(resetOnLongScreenOff = it)) }
            )
        }
    }
}

@Composable
private fun PresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        Color.Transparent
    }
    val textColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = textColor
        )
    }
}

@Composable
private fun DurationSettingRow(
    title: String,
    subtitle: String,
    valueLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
private fun InfoCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Catatan Perilaku Android",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Saat layar istirahat aktif, tombol Kembali dikunci penuh. Sistem Android tidak mengizinkan aplikasi biasa memblokir tombol Home, namun layar istirahat akan tetap muncul di atas Home dan hitungan mundur tetap berjalan sampai selesai atau di-Hiraukan.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun WorkDurationDialog(
    currentSeconds: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var minutesInput by remember { mutableStateOf((currentSeconds / 60).toString()) }
    var secondsInput by remember { mutableStateOf((currentSeconds % 60).toString()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Atur Durasi Layar Aktif") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Masukkan kombinasi menit dan detik (minimal 5 detik, maksimal 120 menit).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = minutesInput,
                        onValueChange = { minutesInput = it.filter(Char::isDigit).take(3) },
                        label = { Text("Menit") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = secondsInput,
                        onValueChange = { secondsInput = it.filter(Char::isDigit).take(2) },
                        label = { Text("Detik") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val m = minutesInput.toIntOrNull() ?: 0
                    val s = secondsInput.toIntOrNull() ?: 0
                    val total = m * 60 + s
                    if (total < TimerSettings.MIN_WORK_SECONDS || total > TimerSettings.MAX_WORK_SECONDS) {
                        errorText = "Durasi harus antara 5 detik hingga 120 menit."
                    } else {
                        onConfirm(total)
                    }
                }
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@Composable
private fun BreakDurationDialog(
    currentSeconds: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var secondsInput by remember { mutableStateOf(currentSeconds.toString()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Atur Durasi Istirahat") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Aturan standar 20-20-20 adalah 20 detik (rentang 5–120 detik).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = secondsInput,
                    onValueChange = { secondsInput = it.filter(Char::isDigit).take(3) },
                    label = { Text("Detik istirahat") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val s = secondsInput.toIntOrNull() ?: 0
                    if (s < TimerSettings.MIN_BREAK_SECONDS || s > TimerSettings.MAX_BREAK_SECONDS) {
                        errorText = "Durasi istirahat harus antara 5 hingga 120 detik."
                    } else {
                        onConfirm(s)
                    }
                }
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
