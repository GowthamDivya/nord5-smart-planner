package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode
import com.example.reminders.SystemStatusHelper
import com.example.ui.MyDayUiState
import com.example.ui.components.AmoledCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.JetBrainsMono
import com.example.util.DateTimeUtils

@Composable
fun SettingsScreen(
    state: MyDayUiState,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetUse24Hour: (Boolean) -> Unit,
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onSetSoundEnabled: (Boolean) -> Unit,
    onSetVibrationEnabled: (Boolean) -> Unit,
    onSetLockScreenVisible: (Boolean) -> Unit,
    onSetSnoozeMinutes: (Int) -> Unit,
    onSetDailySummaryEnabled: (Boolean) -> Unit,
    onSetDailySummaryTime: (Int, Int) -> Unit,
    onSetLocalPrivacy: (Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSendTestNotification: () -> Unit,
    onBackupJson: () -> Unit,
    onRestoreJson: () -> Unit,
    onExportCsv: () -> Unit,
    onShareSchedule: () -> Unit,
    onResetDefault: () -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showSummaryTimePicker by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "PREFERENCES",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            // Appearance
            item {
                AmoledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(title = "Appearance & clock")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = state.settings.themeMode == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    label = { Text(mode.label) },
                                    modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                                )
                            }
                        }
                        SettingSwitchRow(
                            title = "24-hour clock format",
                            subtitle = "Display times as 14:30 instead of 2:30 PM",
                            checked = state.settings.use24HourFormat,
                            onCheckedChange = onSetUse24Hour
                        )
                    }
                }
            }

            // OnePlus Nord 5 & OxygenOS Optimization Hub
            item {
                AmoledCard(
                    borderColor = if (state.deviceStatus.allHealthy) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Smartphone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = "OnePlus Nord 5 • OxygenOS Hub",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Device: ${state.deviceStatus.manufacturerName} • Keep reminders reliable in background",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        HealthRow(
                            icon = Icons.Rounded.NotificationsActive,
                            title = "Notifications permission",
                            healthy = state.deviceStatus.notificationsAllowed,
                            actionLabel = if (state.deviceStatus.notificationsAllowed) "Manage" else "Allow",
                            onClick = {
                                if (!state.deviceStatus.notificationsAllowed) {
                                    onRequestNotificationPermission()
                                } else {
                                    SystemStatusHelper.openNotificationSettings(context)
                                }
                            }
                        )
                        HealthRow(
                            icon = Icons.Rounded.Alarm,
                            title = "Exact alarms (precise reminders)",
                            healthy = state.deviceStatus.exactAlarmsAllowed,
                            actionLabel = if (state.deviceStatus.exactAlarmsAllowed) "Active" else "Enable",
                            onClick = { SystemStatusHelper.openExactAlarmSettings(context) }
                        )
                        HealthRow(
                            icon = Icons.Rounded.BatteryChargingFull,
                            title = "Battery optimization exemption",
                            healthy = state.deviceStatus.batteryUnrestricted,
                            actionLabel = if (state.deviceStatus.batteryUnrestricted) "Unrestricted" else "Optimize",
                            onClick = { SystemStatusHelper.openBatteryOptimizationSettings(context) }
                        )
                        Text(
                            text = "Tip for OxygenOS: Long-press MyDay icon → App info → Battery usage → Allow background activity & Auto-launch.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = { SystemStatusHelper.openAppDetailsSettings(context) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Open App Info Settings")
                        }
                    }
                }
            }

            // Notifications & Reminders
            item {
                AmoledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(title = "Reminders & alerts")
                        SettingSwitchRow(
                            title = "Activity reminders",
                            subtitle = "Notify before scheduled timetable blocks",
                            checked = state.settings.notificationsEnabled,
                            onCheckedChange = onSetNotificationsEnabled
                        )
                        SettingSwitchRow(
                            title = "Sound",
                            subtitle = "Play notification tone on alerts",
                            checked = state.settings.soundEnabled,
                            onCheckedChange = onSetSoundEnabled
                        )
                        SettingSwitchRow(
                            title = "Vibration",
                            subtitle = "Haptic pulse when reminders trigger",
                            checked = state.settings.vibrationEnabled,
                            onCheckedChange = onSetVibrationEnabled
                        )
                        SettingSwitchRow(
                            title = "Show details on lock screen",
                            subtitle = "Display activity titles on secure lock screen",
                            checked = state.settings.lockScreenDetailsVisible,
                            onCheckedChange = onSetLockScreenVisible
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Snooze duration", style = MaterialTheme.typography.bodyMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(5, 10, 15, 30).forEach { mins ->
                                    FilterChip(
                                        selected = state.settings.snoozeDurationMinutes == mins,
                                        onClick = { onSetSnoozeMinutes(mins) },
                                        label = { Text("${mins}m") }
                                    )
                                }
                            }
                        }
                        SettingSwitchRow(
                            title = "Daily motivational summary",
                            subtitle = "Evening recap at ${DateTimeUtils.formatMinute(state.settings.dailySummaryHour * 60 + state.settings.dailySummaryMinute, state.settings.use24HourFormat)}",
                            checked = state.settings.dailySummaryEnabled,
                            onCheckedChange = onSetDailySummaryEnabled
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { showSummaryTimePicker = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Summary time")
                            }
                            OutlinedButton(
                                onClick = onSendTestNotification,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Test alert")
                            }
                        }
                    }
                }
            }

            // Home Screen Widget tip
            item {
                AmoledCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Widgets,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("AMOLED Home Screen Widget", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Pinch your OnePlus home screen → Widgets → MyDay to track your live block and completion % at a glance.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Backup, Export & Data Privacy
            item {
                AmoledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(
                            title = "Backup, export & privacy",
                            subtitle = "100% offline-first • No account required"
                        )
                        SettingSwitchRow(
                            title = "Local privacy mode",
                            subtitle = "Hide activity details from lock screen notifications",
                            checked = state.settings.localOnlyPrivacyMode,
                            onCheckedChange = onSetLocalPrivacy
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = onBackupJson,
                                modifier = Modifier.weight(1f).testTag("backup_json_button")
                            ) {
                                Icon(Icons.Rounded.CloudUpload, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Backup")
                            }
                            OutlinedButton(
                                onClick = onRestoreJson,
                                modifier = Modifier.weight(1f).testTag("restore_json_button")
                            ) {
                                Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Restore")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = onExportCsv,
                                modifier = Modifier.weight(1f).testTag("export_csv_button")
                            ) {
                                Icon(Icons.Rounded.TableChart, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export CSV")
                            }
                            OutlinedButton(
                                onClick = onShareSchedule,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share day")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TextButton(
                                onClick = { showResetConfirm = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Restore sample")
                            }
                            TextButton(
                                onClick = { showClearConfirm = true },
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.DeleteForever, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Clear all")
                            }
                        }
                    }
                }
            }

            // About footer
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "MyDay v1.0 • Stored locally on device",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showSummaryTimePicker) {
        TimePickerDialogWrapper(
            title = "Daily summary time",
            initialMinute = state.settings.dailySummaryHour * 60 + state.settings.dailySummaryMinute,
            is24Hour = state.settings.use24HourFormat,
            onDismiss = { showSummaryTimePicker = false },
            onConfirm = { picked ->
                onSetDailySummaryTime(picked / 60, picked % 60)
                showSummaryTimePicker = false
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Restore sample timetable?") },
            text = { Text("Replaces your current schedule with the editable 12-block starter timetable.") },
            confirmButton = {
                TextButton(onClick = { showResetConfirm = false; onResetDefault() }) { Text("Restore") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear all local data?") },
            text = { Text("This deletes all activities, history logs, and notes from this device.") },
            confirmButton = {
                TextButton(
                    onClick = { showClearConfirm = false; onClearAll() },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete all") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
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
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun HealthRow(
    icon: ImageVector,
    title: String,
    healthy: Boolean,
    actionLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (healthy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(
                    imageVector = if (healthy) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    tint = if (healthy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                )
                Text(
                    text = if (healthy) "Configured" else "Action recommended",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (healthy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                )
            }
        }
        TextButton(onClick = onClick) {
            Text(actionLabel)
        }
    }
}
