package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.GeneratedPlan
import com.example.domain.PlannerParams
import com.example.ui.MyDayUiState
import com.example.ui.components.AmoledCard
import com.example.ui.components.CategoryBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.categoryColor
import com.example.util.DateTimeUtils
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartPlannerScreen(
    state: MyDayUiState,
    params: PlannerParams,
    generatedPlan: GeneratedPlan?,
    onUpdateParams: ((PlannerParams) -> PlannerParams) -> Unit,
    onGenerate: () -> Unit,
    onApplyPlan: (replaceAll: Boolean) -> Unit,
    onDiscardPlan: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activePicker by remember { mutableStateOf<String?>(null) }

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
                        text = "AUTO-ORGANIZER",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Smart Daily Planner",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Set your priorities and constraints. MyDay builds a conflict-free timetable locally on your device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Current Schedule Conflict & Free-Time Inspector
            item {
                AmoledCard(
                    containerColor = if (state.todayConflicts.isEmpty()) {
                        MaterialTheme.colorScheme.surfaceContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                    },
                    borderColor = if (state.todayConflicts.isEmpty()) {
                        MaterialTheme.colorScheme.outlineVariant
                    } else {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (state.todayConflicts.isEmpty()) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.WarningAmber
                                },
                                contentDescription = null,
                                tint = if (state.todayConflicts.isEmpty()) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.error
                                },
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (state.todayConflicts.isEmpty()) {
                                    "No conflicts in today's schedule"
                                } else {
                                    "${state.todayConflicts.size} conflict(s) detected today"
                                },
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        state.todayConflicts.take(3).forEach { c ->
                            Text(
                                text = "• ${c.first.title} overlaps ${c.second.title} by ${c.overlapMinutes}m",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        if (state.freeSlotsToday.isNotEmpty()) {
                            Text(
                                text = "Available free time today:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                state.freeSlotsToday.take(5).forEach { slot ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.secondaryContainer)
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "${DateTimeUtils.formatTimeRange(slot.startMinute, slot.endMinute, state.settings.use24HourFormat)} (${DateTimeUtils.formatDuration(slot.durationMinutes)})",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "Today is fully packed from morning to night.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Sleep & Available Hours
            item {
                AmoledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(title = "Sleep & available hours")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TimeSelectTile(
                                label = "WAKE UP",
                                timeText = DateTimeUtils.formatMinute(params.wakeMinute, state.settings.use24HourFormat),
                                onClick = { activePicker = "wake" },
                                modifier = Modifier.weight(1f)
                            )
                            TimeSelectTile(
                                label = "SLEEP",
                                timeText = DateTimeUtils.formatMinute(params.sleepMinute, state.settings.use24HourFormat),
                                onClick = { activePicker = "sleep" },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        val awakeMin = (params.sleepMinute - params.wakeMinute).coerceAtLeast(0)
                        Text(
                            text = "Awake window: ${DateTimeUtils.formatDuration(awakeMin)} • Rest target: ${DateTimeUtils.formatDuration(DateTimeUtils.durationMinutes(params.sleepMinute, params.wakeMinute))}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Work Schedule
            item {
                AmoledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Work schedule", style = MaterialTheme.typography.titleMedium)
                            Switch(
                                checked = params.workEnabled,
                                onCheckedChange = { checked ->
                                    onUpdateParams { it.copy(workEnabled = checked) }
                                }
                            )
                        }
                        if (params.workEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                TimeSelectTile(
                                    label = "START",
                                    timeText = DateTimeUtils.formatMinute(params.workStartMinute, state.settings.use24HourFormat),
                                    onClick = { activePicker = "work_start" },
                                    modifier = Modifier.weight(1f)
                                )
                                TimeSelectTile(
                                    label = "END",
                                    timeText = DateTimeUtils.formatMinute(params.workEndMinute, state.settings.use24HourFormat),
                                    onClick = { activePicker = "work_end" },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Keep weekends work-free", style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = params.weekendWorkOff,
                                    onCheckedChange = { checked ->
                                        onUpdateParams { it.copy(weekendWorkOff = checked) }
                                    }
                                )
                            }
                        }
                        DurationSliderRow(
                            label = "Lunch break",
                            minutes = params.lunchDurationMin,
                            range = 30f..90f,
                            step = 15,
                            onChange = { m -> onUpdateParams { it.copy(lunchDurationMin = m) } }
                        )
                    }
                }
            }

            // Personal Goals & Balance
            item {
                AmoledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(title = "Daily goals & commitments")
                        DurationSliderRow(
                            label = "Exercise",
                            minutes = params.exerciseDurationMin,
                            range = 0f..120f,
                            step = 15,
                            onChange = { m -> onUpdateParams { it.copy(exerciseDurationMin = m) } }
                        )
                        DurationSliderRow(
                            label = "Family commitments",
                            minutes = params.familyDurationMin,
                            range = 0f..180f,
                            step = 15,
                            onChange = { m -> onUpdateParams { it.copy(familyDurationMin = m) } }
                        )
                        DurationSliderRow(
                            label = "Learning hours",
                            minutes = params.learningDurationMin,
                            range = 0f..180f,
                            step = 15,
                            onChange = { m -> onUpdateParams { it.copy(learningDurationMin = m) } }
                        )
                        OutlinedTextField(
                            value = params.learningTitle,
                            onValueChange = { txt -> onUpdateParams { it.copy(learningTitle = txt) } },
                            label = { Text("Learning focus label") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        DurationSliderRow(
                            label = "Personal development",
                            minutes = params.personalGoalDurationMin,
                            range = 0f..120f,
                            step = 15,
                            onChange = { m -> onUpdateParams { it.copy(personalGoalDurationMin = m) } }
                        )
                        OutlinedTextField(
                            value = params.personalGoalTitle,
                            onValueChange = { txt -> onUpdateParams { it.copy(personalGoalTitle = txt) } },
                            label = { Text("Personal goal label") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Generate Button
            item {
                Button(
                    onClick = onGenerate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("generate_plan_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Generate Smart Timetable", style = MaterialTheme.typography.labelLarge)
                }
            }

            // Generated Plan Preview
            generatedPlan?.let { plan ->
                item {
                    AmoledCard(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("generated_plan_preview")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SectionHeader(
                                title = "Smart plan preview",
                                subtitle = "${DateTimeUtils.formatDuration(plan.totalScheduledMinutes)} scheduled of ${DateTimeUtils.formatDuration(plan.totalAwakeMinutes)} awake"
                            )
                            plan.warnings.forEach { warning ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = warning,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                            plan.activities.forEach { act ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height(28.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(categoryColor(act.categoryEnum))
                                    )
                                    Text(
                                        text = DateTimeUtils.formatMinute(act.startMinuteOfDay, state.settings.use24HourFormat),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(68.dp)
                                    )
                                    Text(
                                        text = act.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    CategoryBadge(act.categoryEnum)
                                }
                            }

                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onDiscardPlan,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Discard")
                                }
                                Button(
                                    onClick = { onApplyPlan(true) },
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .testTag("apply_plan_button")
                                ) {
                                    Text("Apply Plan")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    activePicker?.let { key ->
        val (title, initMin) = when (key) {
            "wake" -> "Wake-up time" to params.wakeMinute
            "sleep" -> "Sleep time" to params.sleepMinute
            "work_start" -> "Work start" to params.workStartMinute
            else -> "Work end" to params.workEndMinute
        }
        TimePickerDialogWrapper(
            title = title,
            initialMinute = initMin,
            is24Hour = state.settings.use24HourFormat,
            onDismiss = { activePicker = null },
            onConfirm = { picked ->
                onUpdateParams {
                    when (key) {
                        "wake" -> it.copy(wakeMinute = picked)
                        "sleep" -> it.copy(sleepMinute = picked)
                        "work_start" -> it.copy(workStartMinute = picked)
                        else -> it.copy(workEndMinute = picked)
                    }
                }
                activePicker = null
            }
        )
    }
}

@Composable
private fun TimeSelectTile(
    label: String,
    timeText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AmoledCard(
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.primary)
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = timeText,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun DurationSliderRow(
    label: String,
    minutes: Int,
    range: ClosedFloatingPointRange<Float>,
    step: Int,
    onChange: (Int) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = if (minutes == 0) "Off" else DateTimeUtils.formatDuration(minutes),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }
        val stepsCount = (((range.endInclusive - range.start) / step) - 1).toInt().coerceAtLeast(0)
        Slider(
            value = minutes.toFloat().coerceIn(range.start, range.endInclusive),
            onValueChange = { raw ->
                val snapped = ((raw / step).roundToInt() * step).coerceIn(range.start.toInt(), range.endInclusive.toInt())
                onChange(snapped)
            },
            valueRange = range,
            steps = stepsCount
        )
    }
}
