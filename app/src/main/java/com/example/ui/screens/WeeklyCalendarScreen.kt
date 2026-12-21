package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ActivityEntity
import com.example.domain.ScheduleEngine
import com.example.ui.MyDayUiState
import com.example.ui.components.AmoledCard
import com.example.ui.components.CategoryBadge
import com.example.ui.components.PriorityDot
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.categoryColor
import com.example.util.DateTimeUtils

@Composable
fun WeeklyCalendarScreen(
    state: MyDayUiState,
    onSelectDay: (Int) -> Unit,
    onEditActivity: (ActivityEntity) -> Unit,
    onDeleteActivity: (ActivityEntity) -> Unit,
    onCopyDay: (sourceDay: Int, targetDays: Set<Int>, replace: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedDay = state.selectedWeekDayIndex
    val dayItems = remember(state.allActivities, selectedDay) {
        ScheduleEngine.activitiesForDay(state.allActivities, selectedDay)
    }
    val conflicts = remember(dayItems) { ScheduleEngine.detectOverlaps(dayItems) }
    val conflictingIds = remember(dayItems) { ScheduleEngine.findConflictingIds(dayItems) }

    var showTimeGrid by remember { mutableStateOf(true) }
    var showCopyDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "WEEKLY TIMETABLE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = DateTimeUtils.DAY_FULL_LABELS[selectedDay],
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showCopyDialog = true },
                        modifier = Modifier.testTag("week_copy_day_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy day timetable",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { showTimeGrid = !showTimeGrid },
                        modifier = Modifier.testTag("week_toggle_view_button")
                    ) {
                        Icon(
                            imageVector = if (showTimeGrid) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                            contentDescription = "Switch calendar view",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Monday–Sunday Pill Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DateTimeUtils.DAY_SHORT_LABELS.forEachIndexed { dayIdx, label ->
                    val count = remember(state.allActivities, dayIdx) {
                        ScheduleEngine.activitiesForDay(state.allActivities, dayIdx).size
                    }
                    val hasOverlap = remember(state.allActivities, dayIdx) {
                        ScheduleEngine.detectOverlaps(
                            ScheduleEngine.activitiesForDay(state.allActivities, dayIdx)
                        ).isNotEmpty()
                    }
                    val isSelected = selectedDay == dayIdx
                    val isToday = state.todayDayIndex == dayIdx

                    Surface(
                        onClick = { onSelectDay(dayIdx) },
                        shape = RoundedCornerShape(16.dp),
                        color = when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.surfaceContainer
                        },
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("week_day_chip_$dayIdx")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            hasOverlap -> MaterialTheme.colorScheme.error
                                            isToday && !isSelected -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                                        }
                                    )
                            )
                        }
                    }
                }
            }

            // Conflict warning banner if overlaps detected
            if (conflicts.isNotEmpty()) {
                AmoledCard(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "${conflicts.size} schedule overlap(s) detected: ${conflicts.first().first.title} & ${conflicts.first().second.title} (${conflicts.first().overlapMinutes}m)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (showTimeGrid) {
                VisualTimeBlockGrid(
                    activities = dayItems,
                    conflictingIds = conflictingIds,
                    use24Hour = state.settings.use24HourFormat,
                    onEdit = onEditActivity,
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(dayItems, key = { it.id }) { act ->
                        val isOverlap = conflictingIds.contains(act.id)
                        AmoledCard(
                            borderColor = if (isOverlap) MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                            else MaterialTheme.colorScheme.outlineVariant,
                            onClick = { onEditActivity(act) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(categoryColor(act.categoryEnum))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = act.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = DateTimeUtils.formatTimeRange(
                                            act.startMinuteOfDay,
                                            act.endMinuteOfDay,
                                            state.settings.use24HourFormat
                                        ) + " • ${DateTimeUtils.formatDuration(act.durationMinutes)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isOverlap) MaterialTheme.colorScheme.error
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        CategoryBadge(act.categoryEnum)
                                        PriorityDot(act.priorityEnum)
                                    }
                                }
                                IconButton(onClick = { onEditActivity(act) }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteActivity(act) }) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Delete",
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                    if (dayItems.isEmpty()) {
                        item {
                            AmoledCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("No activities scheduled", style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.height(6.dp))
                                    OutlinedButton(onClick = { showCopyDialog = true }) {
                                        Text("Copy another day")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCopyDialog) {
        CopyDayDialog(
            sourceDayIndex = selectedDay,
            onDismiss = { showCopyDialog = false },
            onConfirm = { targets, replace ->
                onCopyDay(selectedDay, targets, replace)
                showCopyDialog = false
            }
        )
    }
}

@Composable
private fun VisualTimeBlockGrid(
    activities: List<ActivityEntity>,
    conflictingIds: Set<Long>,
    use24Hour: Boolean,
    onEdit: (ActivityEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val startHour = 5
    val endHour = 24
    val hourHeight = 56.dp
    val totalHeight = hourHeight * (endHour - startHour)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 12.dp, end = 16.dp, top = 8.dp, bottom = 110.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHeight)
        ) {
            // Hour gridlines
            for (h in startHour until endHour) {
                val topOffset = hourHeight * (h - startHour)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = topOffset),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = DateTimeUtils.formatMinute(h * 60, use24Hour),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(58.dp)
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        modifier = Modifier
                            .weight(1f)
                            .padding(top = 6.dp)
                    )
                }
            }

            // Proportional activity blocks
            activities.forEach { act ->
                val blockStart = act.startMinuteOfDay.coerceIn(startHour * 60, endHour * 60 - 15)
                val blockEnd = if (act.isOvernight) endHour * 60 else act.endMinuteOfDay.coerceIn(blockStart + 15, endHour * 60)
                val topDp = hourHeight * ((blockStart - startHour * 60) / 60f)
                val heightDp = (hourHeight * ((blockEnd - blockStart) / 60f)).coerceAtLeast(30.dp)
                val color = categoryColor(act.categoryEnum)
                val isOverlap = conflictingIds.contains(act.id)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 66.dp, end = if (isOverlap) 12.dp else 0.dp)
                        .offset(y = topDp)
                        .height(heightDp - 2.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(color.copy(alpha = 0.18f))
                        .border(
                            width = if (isOverlap) 1.5.dp else 1.dp,
                            color = if (isOverlap) MaterialTheme.colorScheme.error else color.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onEdit(act) }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .fillMaxSize()
                            .padding(vertical = 2.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(color)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = act.title + if (isOverlap) " • Overlap" else "",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (heightDp >= 44.dp) {
                            Text(
                                text = DateTimeUtils.formatTimeRange(
                                    act.startMinuteOfDay,
                                    act.endMinuteOfDay,
                                    use24Hour
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CopyDayDialog(
    sourceDayIndex: Int,
    onDismiss: () -> Unit,
    onConfirm: (Set<Int>, Boolean) -> Unit
) {
    var selectedTargets by remember { mutableStateOf(setOf<Int>()) }
    var replaceExisting by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Copy ${DateTimeUtils.DAY_FULL_LABELS[sourceDayIndex]} to…") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DateTimeUtils.DAY_FULL_LABELS.forEachIndexed { idx, name ->
                    if (idx == sourceDayIndex) return@forEachIndexed
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedTargets = if (selectedTargets.contains(idx)) {
                                    selectedTargets - idx
                                } else {
                                    selectedTargets + idx
                                }
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = selectedTargets.contains(idx),
                            onCheckedChange = { checked ->
                                selectedTargets = if (checked) selectedTargets + idx else selectedTargets - idx
                            }
                        )
                        Text(name, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Replace target day blocks", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = replaceExisting, onCheckedChange = { replaceExisting = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(selectedTargets, replaceExisting) },
                enabled = selectedTargets.isNotEmpty()
            ) {
                Text("Copy")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
