package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.local.ActivityEntity
import com.example.data.model.ActivityCategory
import com.example.data.model.Priority
import com.example.domain.ScheduleEngine
import com.example.ui.components.AmoledCard
import com.example.ui.components.CategoryBadge
import com.example.ui.components.categoryIcon
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.categoryColor
import com.example.util.DateTimeUtils

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TimetableCreatorScreen(
    existingActivity: ActivityEntity?,
    allActivities: List<ActivityEntity>,
    use24Hour: Boolean,
    defaultReminderMinutes: Int,
    initialDayIndex: Int,
    onSave: (ActivityEntity) -> Unit,
    onDelete: (ActivityEntity) -> Unit,
    onReorder: (List<ActivityEntity>) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Edit/Create, 1 = Drag & Reorder

    var title by remember(existingActivity) { mutableStateOf(existingActivity?.title ?: "") }
    var notes by remember(existingActivity) { mutableStateOf(existingActivity?.notes ?: "") }
    var category by remember(existingActivity) {
        mutableStateOf(existingActivity?.categoryEnum ?: ActivityCategory.LEARNING)
    }
    var priority by remember(existingActivity) {
        mutableStateOf(existingActivity?.priorityEnum ?: Priority.MEDIUM)
    }
    var startMin by remember(existingActivity) {
        mutableIntStateOf(existingActivity?.startMinuteOfDay ?: 19 * 60)
    }
    var endMin by remember(existingActivity) {
        mutableIntStateOf(existingActivity?.endMinuteOfDay ?: 20 * 60)
    }
    var daysMask by remember(existingActivity) {
        mutableIntStateOf(
            existingActivity?.daysOfWeekMask
                ?: DateTimeUtils.ALL_DAYS_MASK
        )
    }
    var isRecurring by remember(existingActivity) {
        mutableStateOf(existingActivity?.isRecurring ?: true)
    }
    var reminderEnabled by remember(existingActivity) {
        mutableStateOf(existingActivity?.reminderEnabled ?: true)
    }
    var reminderLeadMin by remember(existingActivity) {
        mutableIntStateOf(existingActivity?.reminderMinutesBefore ?: defaultReminderMinutes)
    }

    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var titleError by remember { mutableStateOf(false) }

    // Live conflict detection for preview
    val draftEntity = ActivityEntity(
        id = existingActivity?.id ?: -999L,
        title = title.ifBlank { "Draft" },
        notes = notes,
        category = category.name,
        startMinuteOfDay = startMin,
        endMinuteOfDay = endMin,
        daysOfWeekMask = if (isRecurring) daysMask else DateTimeUtils.dayBit(initialDayIndex),
        isRecurring = isRecurring,
        priority = priority.name,
        reminderEnabled = reminderEnabled,
        reminderMinutesBefore = reminderLeadMin,
        sortOrder = existingActivity?.sortOrder ?: allActivities.size
    )
    val overlappingTitles = remember(startMin, endMin, daysMask, isRecurring, allActivities) {
        val others = allActivities.filter { it.id != existingActivity?.id }
        others.filter { other ->
            val sharesDay = (0..6).any { d ->
                DateTimeUtils.isDaySelected(draftEntity.daysOfWeekMask, d) &&
                    DateTimeUtils.isDaySelected(other.daysOfWeekMask, d)
            }
            sharesDay && ScheduleEngine.overlapMinutes(draftEntity, other) > 0
        }.map { it.title }.distinct()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("creator_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                title = {
                    Text(
                        text = if (existingActivity == null) "New Activity" else "Edit Activity",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                actions = {
                    if (existingActivity != null) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("creator_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Delete activity",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background,
                modifier = Modifier.widthIn(max = 680.dp)
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Details") },
                    icon = { Icon(Icons.Rounded.Schedule, null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Reorder") },
                    icon = { Icon(Icons.Rounded.SwapVert, null, modifier = Modifier.size(18.dp)) }
                )
            }

            if (selectedTab == 0) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 680.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Title & notes
                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            if (it.isNotBlank()) titleError = false
                        },
                        label = { Text("Activity name") },
                        placeholder = { Text("e.g., Java and DSA learning") },
                        isError = titleError,
                        supportingText = if (titleError) {
                            { Text("Please enter an activity title") }
                        } else null,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("creator_title_input")
                    )

                    // Time range pickers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AmoledCard(
                            onClick = { showStartPicker = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("creator_start_time_button")
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "START TIME",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = DateTimeUtils.formatMinute(startMin, use24Hour),
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        AmoledCard(
                            onClick = { showEndPicker = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("creator_end_time_button")
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "END TIME",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = DateTimeUtils.formatMinute(endMin, use24Hour),
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Text(
                        text = "Duration: ${DateTimeUtils.formatDuration(DateTimeUtils.durationMinutes(startMin, endMin))}" +
                            if (endMin <= startMin) " (overnight block)" else "",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Conflict alert
                    if (overlappingTitles.isNotEmpty()) {
                        AmoledCard(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                            borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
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
                                    text = "Overlaps with: ${overlappingTitles.joinToString(", ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Days of week
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Repeat days",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { daysMask = DateTimeUtils.ALL_DAYS_MASK }) {
                                    Text("All")
                                }
                                TextButton(onClick = { daysMask = DateTimeUtils.WEEKDAYS_MASK }) {
                                    Text("Mon–Fri")
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            DateTimeUtils.DAY_INITIALS.forEachIndexed { index, initial ->
                                val selected = DateTimeUtils.isDaySelected(daysMask, index)
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                        .border(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant,
                                            CircleShape
                                        )
                                        .clickable {
                                            daysMask = DateTimeUtils.toggleDay(daysMask, index)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = initial,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Category selector
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(text = "Category", style = MaterialTheme.typography.titleSmall)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ActivityCategory.entries.forEach { cat ->
                                val tint = categoryColor(cat)
                                val selected = category == cat
                                FilterChip(
                                    selected = selected,
                                    onClick = { category = cat },
                                    label = { Text(cat.label) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = categoryIcon(cat),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = if (selected) tint else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = tint.copy(alpha = 0.2f),
                                        selectedLabelColor = tint
                                    )
                                )
                            }
                        }
                    }

                    // Priority selector
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(text = "Priority", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Priority.entries.forEach { p ->
                                FilterChip(
                                    selected = priority == p,
                                    onClick = { priority = p },
                                    label = { Text(p.label) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Recurring & Reminder Card
                    AmoledCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Recurring activity", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Repeats automatically on selected days",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(checked = isRecurring, onCheckedChange = { isRecurring = it })
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text("Reminder notification", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            if (reminderEnabled) "Alerts ${if (reminderLeadMin == 0) "at start time" else "$reminderLeadMin min before"}"
                                            else "Silent (no notification)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                            }

                            if (reminderEnabled) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(0, 5, 10, 15, 30).forEach { mins ->
                                        FilterChip(
                                            selected = reminderLeadMin == mins,
                                            onClick = { reminderLeadMin = mins },
                                            label = { Text(if (mins == 0) "At time" else "${mins}m") }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Notes
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes (optional)") },
                        placeholder = { Text("Goals, checklist, or preparation tips…") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("creator_notes_input")
                    )

                    // Save Button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onBack,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                if (title.isBlank()) {
                                    titleError = true
                                    return@Button
                                }
                                val finalMask = if (daysMask == 0) DateTimeUtils.dayBit(initialDayIndex) else daysMask
                                onSave(
                                    ActivityEntity(
                                        id = existingActivity?.id ?: 0L,
                                        title = title.trim(),
                                        notes = notes.trim(),
                                        category = category.name,
                                        startMinuteOfDay = startMin,
                                        endMinuteOfDay = endMin,
                                        daysOfWeekMask = finalMask,
                                        isRecurring = isRecurring,
                                        priority = priority.name,
                                        reminderEnabled = reminderEnabled,
                                        reminderMinutesBefore = reminderLeadMin,
                                        sortOrder = existingActivity?.sortOrder ?: allActivities.size
                                    )
                                )
                            },
                            modifier = Modifier
                                .weight(1.5f)
                                .testTag("creator_save_button")
                        ) {
                            Text(if (existingActivity == null) "Save Activity" else "Update Activity")
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            } else {
                // Drag and Drop Reorder Tab
                ReorderActivitiesTab(
                    activities = allActivities,
                    use24Hour = use24Hour,
                    onReorder = onReorder,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 680.dp)
                )
            }
        }
    }

    if (showStartPicker) {
        TimePickerDialogWrapper(
            title = "Select start time",
            initialMinute = startMin,
            is24Hour = use24Hour,
            onDismiss = { showStartPicker = false },
            onConfirm = { newMin ->
                startMin = newMin
                showStartPicker = false
            }
        )
    }

    if (showEndPicker) {
        TimePickerDialogWrapper(
            title = "Select end time",
            initialMinute = endMin,
            is24Hour = use24Hour,
            onDismiss = { showEndPicker = false },
            onConfirm = { newMin ->
                endMin = newMin
                showEndPicker = false
            }
        )
    }

    if (showDeleteConfirm && existingActivity != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete activity?") },
            text = { Text("Remove \"${existingActivity.title}\" from your timetable and cancel its reminders?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existingActivity)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ReorderActivitiesTab(
    activities: List<ActivityEntity>,
    use24Hour: Boolean,
    onReorder: (List<ActivityEntity>) -> Unit,
    modifier: Modifier = Modifier
) {
    var localList by remember(activities) { mutableStateOf(activities.sortedBy { it.sortOrder }) }
    var draggedIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    Column(modifier = modifier.fillMaxSize()) {
        Text(
            text = "Long-press & drag any card or use the arrows to arrange your preferred priority order.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(localList, key = { _, item -> item.id }) { index, item ->
                val isDragging = draggedIndex == index
                AmoledCard(
                    containerColor = if (isDragging) {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    borderColor = if (isDragging) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (isDragging) 10f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragging) dragOffsetY else 0f
                            scaleX = if (isDragging) 1.02f else 1f
                            scaleY = if (isDragging) 1.02f else 1f
                        }
                        .pointerInput(localList.size) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    draggedIndex = index
                                    dragOffsetY = 0f
                                },
                                onDragEnd = {
                                    draggedIndex = null
                                    dragOffsetY = 0f
                                    onReorder(localList)
                                },
                                onDragCancel = {
                                    draggedIndex = null
                                    dragOffsetY = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragOffsetY += dragAmount.y
                                    val rowHeightPx = 82.dp.toPx()
                                    val cur = draggedIndex ?: return@detectDragGesturesAfterLongPress
                                    if (dragOffsetY > rowHeightPx && cur < localList.lastIndex) {
                                        val mutable = localList.toMutableList()
                                        val moved = mutable.removeAt(cur)
                                        mutable.add(cur + 1, moved)
                                        localList = mutable
                                        draggedIndex = cur + 1
                                        dragOffsetY -= rowHeightPx
                                    } else if (dragOffsetY < -rowHeightPx && cur > 0) {
                                        val mutable = localList.toMutableList()
                                        val moved = mutable.removeAt(cur)
                                        mutable.add(cur - 1, moved)
                                        localList = mutable
                                        draggedIndex = cur - 1
                                        dragOffsetY += rowHeightPx
                                    }
                                }
                            )
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DragHandle,
                            contentDescription = "Drag handle",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = DateTimeUtils.formatTimeRange(
                                        item.startMinuteOfDay,
                                        item.endMinuteOfDay,
                                        use24Hour
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                CategoryBadge(item.categoryEnum)
                            }
                        }
                        IconButton(
                            onClick = {
                                if (index > 0) {
                                    val mutable = localList.toMutableList()
                                    val moved = mutable.removeAt(index)
                                    mutable.add(index - 1, moved)
                                    localList = mutable
                                    onReorder(mutable)
                                }
                            },
                            enabled = index > 0
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                if (index < localList.lastIndex) {
                                    val mutable = localList.toMutableList()
                                    val moved = mutable.removeAt(index)
                                    mutable.add(index + 1, moved)
                                    localList = mutable
                                    onReorder(mutable)
                                }
                            },
                            enabled = index < localList.lastIndex
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialogWrapper(
    title: String,
    initialMinute: Int,
    is24Hour: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val safeMin = ((initialMinute % 1440) + 1440) % 1440
    val pickerState = rememberTimePickerState(
        initialHour = safeMin / 60,
        initialMinute = safeMin % 60,
        is24Hour = is24Hour
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TimePicker(state = pickerState)
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(pickerState.hour * 60 + pickerState.minute) }) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
