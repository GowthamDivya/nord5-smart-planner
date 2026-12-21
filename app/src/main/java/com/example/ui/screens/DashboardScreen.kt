package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ActivityEntity
import com.example.data.model.CompletionStatus
import com.example.domain.ScheduleEngine
import com.example.ui.MyDayUiState
import com.example.ui.components.AmoledCard
import com.example.ui.components.CategoryBadge
import com.example.ui.components.CompletionRing
import com.example.ui.components.PriorityDot
import com.example.ui.components.SectionHeader
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.categoryColor
import com.example.util.DateTimeUtils

@Composable
fun DashboardScreen(
    state: MyDayUiState,
    onToggleDone: (ActivityEntity) -> Unit,
    onMarkSkipped: (ActivityEntity) -> Unit,
    onRescheduleNextFree: (ActivityEntity) -> Unit,
    onEditActivity: (ActivityEntity) -> Unit,
    onOpenSettings: () -> Unit,
    onDismissOxygenBanner: () -> Unit,
    onOpenSmartPlanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val conflictingIds = remember(state.todayActivities) {
        ScheduleEngine.findConflictingIds(state.todayActivities)
    }
    val clockParts = remember(state.nowMillis, state.settings.use24HourFormat) {
        DateTimeUtils.formatClockParts(state.nowMillis, state.settings.use24HourFormat)
    }
    val showSecondsColon = ((state.nowMillis / 1000L) % 2L) == 0L

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("dashboard_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 110.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header: greeting, date & live digital clock
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = DateTimeUtils.greetingForHour(state.nowMillis).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = DateTimeUtils.formatDateHeader(state.nowMillis),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        // Streak Pill
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = "Current streak",
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${state.analytics.overallStreak}d",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Live Digital Clock Bar
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.large)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.surfaceContainer,
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    )
                                )
                            )
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                                MaterialTheme.shapes.large
                            )
                            .padding(horizontal = 18.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = clockParts.first,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = JetBrainsMono,
                                fontSize = 42.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = ":",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = JetBrainsMono,
                                fontSize = 42.sp
                            ),
                            color = if (showSecondsColon) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                            }
                        )
                        Text(
                            text = clockParts.second,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = JetBrainsMono,
                                fontSize = 42.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = clockParts.third,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMono,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        Spacer(Modifier.weight(1f))
                        CompletionRing(
                            progress = state.completionPercent / 100f,
                            size = 64.dp,
                            strokeWidth = 7.dp
                        )
                    }
                }
            }

            // Summary KPI strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickMetricPill(
                        label = "Completed",
                        value = state.completedCount.toString(),
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    QuickMetricPill(
                        label = "Remaining",
                        value = state.remainingCount.toString(),
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    QuickMetricPill(
                        label = "Missed",
                        value = state.missedTodayActivities.size.toString(),
                        accent = if (state.missedTodayActivities.isNotEmpty()) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // OxygenOS / Reminder health banner (only if something needs attention and not dismissed)
            item {
                AnimatedVisibility(
                    visible = !state.deviceStatus.allHealthy && !state.settings.oxygenBannerDismissed
                ) {
                    AmoledCard(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                        borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BatteryAlert,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (state.deviceStatus.isOnePlusOrOppo) {
                                        "Optimize reminders for OxygenOS"
                                    } else {
                                        "Reminder permissions need attention"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Enable notifications, exact alarms & unrestricted battery for on-time alerts.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("oxygen_fix_button")
                            ) {
                                Text("Fix", color = MaterialTheme.colorScheme.tertiary)
                            }
                            IconButton(onClick = onDismissOxygenBanner) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss tip",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Now Playing / Current Activity Hero Card
            item {
                val current = state.currentActivity
                if (current != null) {
                    val catColor = categoryColor(current.categoryEnum)
                    val isDone = state.todayLogMap[current.id]?.status == CompletionStatus.COMPLETED.name
                    val progress = ScheduleEngine.progressThroughActivity(current, state.currentMinute)
                    AmoledCard(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        borderColor = catColor.copy(alpha = 0.55f),
                        onClick = { onEditActivity(current) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("current_activity_card")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(catColor)
                                    )
                                    Text(
                                        text = "ACTIVE NOW",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = catColor
                                    )
                                }
                                Text(
                                    text = DateTimeUtils.formatTimeRange(
                                        current.startMinuteOfDay,
                                        current.endMinuteOfDay,
                                        state.settings.use24HourFormat
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = current.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (current.notes.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = current.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(Modifier.height(12.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = catColor,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { onToggleDone(current) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isDone) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.primary,
                                        contentColor = if (isDone) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("current_complete_button")
                                ) {
                                    Icon(
                                        imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isDone) "Completed" else "Mark done")
                                }
                                OutlinedButton(
                                    onClick = { onRescheduleNextFree(current) },
                                    modifier = Modifier.testTag("current_reschedule_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapHoriz,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Shift")
                                }
                            }
                        }
                    }
                }
            }

            // Up Next Card
            state.nextActivity?.let { next ->
                item {
                    val minsUntil = (next.startMinuteOfDay - state.currentMinute).coerceAtLeast(1)
                    AmoledCard(
                        onClick = { onEditActivity(next) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("next_activity_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "UP NEXT • IN ${DateTimeUtils.formatDuration(minsUntil)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = next.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = DateTimeUtils.formatMinute(
                                    next.startMinuteOfDay,
                                    state.settings.use24HourFormat
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Missed-task recovery banner
            if (state.missedTodayActivities.isNotEmpty()) {
                item {
                    AmoledCard(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                        borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.35f),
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
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Missed-task recovery (${state.missedTodayActivities.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            state.missedTodayActivities.take(3).forEach { missedAct ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = missedAct.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Was ${DateTimeUtils.formatMinute(missedAct.startMinuteOfDay, state.settings.use24HourFormat)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    TextButton(onClick = { onRescheduleNextFree(missedAct) }) {
                                        Text("Move")
                                    }
                                    TextButton(onClick = { onToggleDone(missedAct) }) {
                                        Text("Done", color = MaterialTheme.colorScheme.primary)
                                    }
                                    TextButton(onClick = { onMarkSkipped(missedAct) }) {
                                        Text("Skip", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Timeline Header
            item {
                Spacer(Modifier.height(4.dp))
                SectionHeader(
                    title = "Today's timetable",
                    subtitle = "${state.todayActivities.size} scheduled blocks" +
                        if (state.todayConflicts.isNotEmpty()) " • ${state.todayConflicts.size} overlap(s)" else "",
                    trailing = {
                        TextButton(
                            onClick = onOpenSmartPlanner,
                            modifier = Modifier.testTag("dashboard_smart_plan_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Organize")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (state.todayActivities.isEmpty()) {
                item {
                    AmoledCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Nothing scheduled today",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Tap + to add an activity or open the Smart Planner to build your day automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = state.todayActivities,
                    key = { _, item -> item.id }
                ) { index, activity ->
                    val status = CompletionStatus.fromName(
                        state.todayLogMap[activity.id]?.status ?: CompletionStatus.PENDING.name
                    )
                    val isCurrent = state.currentActivity?.id == activity.id
                    val isMissed = ScheduleEngine.isActivityMissed(activity, status, state.currentMinute)
                    val hasConflict = conflictingIds.contains(activity.id)

                    TimelineRow(
                        activity = activity,
                        status = status,
                        isCurrent = isCurrent,
                        isMissed = isMissed,
                        hasConflict = hasConflict,
                        isFirst = index == 0,
                        isLast = index == state.todayActivities.lastIndex,
                        use24Hour = state.settings.use24HourFormat,
                        onToggleDone = { onToggleDone(activity) },
                        onClick = { onEditActivity(activity) }
                    )
                }
            }

            // Daily Motivational Summary Card
            item {
                Spacer(Modifier.height(4.dp))
                AmoledCard(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "DAILY SUMMARY",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = state.dailySummary.headline,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = state.dailySummary.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickMetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    AmoledCard(modifier = modifier) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold
                ),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TimelineRow(
    activity: ActivityEntity,
    status: CompletionStatus,
    isCurrent: Boolean,
    isMissed: Boolean,
    hasConflict: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    use24Hour: Boolean,
    onToggleDone: () -> Unit,
    onClick: () -> Unit
) {
    val accent = categoryColor(activity.categoryEnum)
    val isDone = status == CompletionStatus.COMPLETED
    val isSkipped = status == CompletionStatus.SKIPPED
    val lineColor = MaterialTheme.colorScheme.outlineVariant

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        // Time column
        Column(
            modifier = Modifier
                .width(64.dp)
                .padding(top = 14.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = DateTimeUtils.formatMinute(activity.startMinuteOfDay, use24Hour)
                    .replace(" AM", "\nAM")
                    .replace(" PM", "\nPM"),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                    lineHeight = 13.sp
                ),
                color = if (isCurrent) accent else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Timeline dot & vertical rail
        Box(
            modifier = Modifier
                .width(28.dp)
                .height(92.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val centerX = size.width / 2f
                val dotY = 24.dp.toPx()
                if (!isFirst) {
                    drawLine(
                        color = lineColor,
                        start = Offset(centerX, 0f),
                        end = Offset(centerX, dotY - 7.dp.toPx()),
                        strokeWidth = 2.dp.toPx()
                    )
                }
                if (!isLast) {
                    drawLine(
                        color = lineColor,
                        start = Offset(centerX, dotY + 7.dp.toPx()),
                        end = Offset(centerX, size.height),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }
            Box(
                modifier = Modifier
                    .padding(top = 16.dp)
                    .size(if (isCurrent) 14.dp else 10.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isDone -> MaterialTheme.colorScheme.primary
                            isCurrent -> accent
                            isMissed -> MaterialTheme.colorScheme.error
                            else -> accent.copy(alpha = 0.65f)
                        }
                    )
                    .then(
                        if (isCurrent) {
                            Modifier.border(3.dp, accent.copy(alpha = 0.3f), CircleShape)
                        } else {
                            Modifier
                        }
                    )
            )
        }

        // Activity Card
        AmoledCard(
            onClick = onClick,
            containerColor = when {
                isCurrent -> MaterialTheme.colorScheme.surfaceContainerHigh
                isDone -> MaterialTheme.colorScheme.surfaceContainerLow
                else -> MaterialTheme.colorScheme.surfaceContainer
            },
            borderColor = when {
                hasConflict -> MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                isCurrent -> accent.copy(alpha = 0.6f)
                else -> MaterialTheme.colorScheme.outlineVariant
            },
            modifier = Modifier
                .weight(1f)
                .testTag("timeline_item_${activity.id}")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CategoryBadge(activity.categoryEnum)
                        PriorityDot(activity.priorityEnum)
                        if (activity.reminderEnabled) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = "Reminder on",
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = activity.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            textDecoration = if (isDone || isSkipped) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (isDone || isSkipped) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = DateTimeUtils.formatDuration(activity.durationMinutes) +
                            if (activity.isOvernight) " • Overnight" else "" +
                            if (isMissed) " • Missed" else "" +
                            if (isSkipped) " • Skipped" else "" +
                            if (hasConflict) " • Overlap!" else "",
                        style = MaterialTheme.typography.labelMedium,
                        color = when {
                            hasConflict || isMissed -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                // 48dp touch target completion toggle
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleDone)
                        .testTag("toggle_done_${activity.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(
                                if (isDone) MaterialTheme.colorScheme.primary else Color.Transparent
                            )
                            .border(
                                width = 2.dp,
                                color = if (isDone) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    accent.copy(alpha = 0.7f)
                                },
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isDone) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Mark pending",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
