package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MyDayApp
import com.example.data.backup.BackupManager
import com.example.data.local.ActivityEntity
import com.example.data.local.ActivityLogEntity
import com.example.data.model.CompletionStatus
import com.example.data.model.ThemeMode
import com.example.data.prefs.UserSettings
import com.example.domain.AnalyticsSnapshot
import com.example.domain.DailySummary
import com.example.domain.GeneratedPlan
import com.example.domain.PlannerParams
import com.example.domain.ScheduleConflict
import com.example.domain.ScheduleEngine
import com.example.domain.TimeSlot
import com.example.reminders.DeviceOptimizationStatus
import com.example.reminders.ReminderReceiver
import com.example.reminders.ReminderScheduler
import com.example.reminders.SystemStatusHelper
import com.example.util.DateTimeUtils
import com.example.widget.MyDayWidgetProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MyDayUiState(
    val isLoading: Boolean = true,
    val nowMillis: Long = System.currentTimeMillis(),
    val todayEpochDay: Long = DateTimeUtils.todayEpochDay(),
    val todayDayIndex: Int = DateTimeUtils.currentDayIndex(),
    val currentMinute: Int = DateTimeUtils.currentMinuteOfDay(),
    val selectedWeekDayIndex: Int = DateTimeUtils.currentDayIndex(),
    val allActivities: List<ActivityEntity> = emptyList(),
    val todayActivities: List<ActivityEntity> = emptyList(),
    val todayLogMap: Map<Long, ActivityLogEntity> = emptyMap(),
    val todayConflicts: List<ScheduleConflict> = emptyList(),
    val currentActivity: ActivityEntity? = null,
    val nextActivity: ActivityEntity? = null,
    val missedTodayActivities: List<ActivityEntity> = emptyList(),
    val freeSlotsToday: List<TimeSlot> = emptyList(),
    val completionPercent: Int = 0,
    val completedCount: Int = 0,
    val remainingCount: Int = 0,
    val dailySummary: DailySummary = ScheduleEngine.buildDailySummary(0, 0, 0, 0, 0),
    val analytics: AnalyticsSnapshot = ScheduleEngine.computeAnalytics(emptyList(), emptyList()),
    val settings: UserSettings = UserSettings(),
    val deviceStatus: DeviceOptimizationStatus = DeviceOptimizationStatus(
        notificationsAllowed = true,
        exactAlarmsAllowed = true,
        batteryUnrestricted = true,
        isOnePlusOrOppo = false,
        manufacturerName = "Android"
    ),
    val snackbarMessage: String? = null
)

class MyDayViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MyDayApp
    private val repository = app.repository
    private val settingsRepo = app.settingsRepository

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    private val _selectedWeekDay = MutableStateFlow(DateTimeUtils.currentDayIndex())
    private val _deviceStatus = MutableStateFlow(SystemStatusHelper.checkStatus(application))
    private val _snackbarMessage = MutableStateFlow<String?>(null)

    private val _plannerParams = MutableStateFlow(PlannerParams())
    val plannerParams: StateFlow<PlannerParams> = _plannerParams.asStateFlow()

    private val _generatedPlan = MutableStateFlow<GeneratedPlan?>(null)
    val generatedPlan: StateFlow<GeneratedPlan?> = _generatedPlan.asStateFlow()

    val uiState: StateFlow<MyDayUiState> = combine(
        repository.allActivities,
        repository.allLogs,
        settingsRepo.settingsFlow,
        _nowMillis,
        _selectedWeekDay
    ) { activities, logs, settings, nowMillis, selectedDay ->
        val todayEpoch = DateTimeUtils.todayEpochDay(nowMillis)
        val todayIdx = DateTimeUtils.epochDayToDayIndex(todayEpoch)
        val currentMin = DateTimeUtils.currentMinuteOfDay(nowMillis)

        val todayItems = ScheduleEngine.activitiesForDay(activities, todayIdx)
        val todayLogs = logs.filter { it.dateEpochDay == todayEpoch }.associateBy { it.activityId }
        val conflicts = ScheduleEngine.detectOverlaps(todayItems)

        val trackable = todayItems.filterNot { it.isOvernight && it.title == "Sleep" }
        val completedCount = trackable.count {
            todayLogs[it.id]?.status == CompletionStatus.COMPLETED.name
        }
        val skippedCount = trackable.count {
            todayLogs[it.id]?.status == CompletionStatus.SKIPPED.name
        }
        val remainingCount = (trackable.size - completedCount - skippedCount).coerceAtLeast(0)
        val pct = if (trackable.isEmpty()) 0 else (completedCount * 100) / trackable.size

        val currentAct = todayItems.firstOrNull { ScheduleEngine.isActivityActiveNow(it, currentMin) }
        val nextAct = todayItems.firstOrNull { it.startMinuteOfDay > currentMin }
        val missed = trackable.filter { act ->
            val status = CompletionStatus.fromName(todayLogs[act.id]?.status ?: "PENDING")
            ScheduleEngine.isActivityMissed(act, status, currentMin)
        }
        val freeSlots = ScheduleEngine.findFreeSlots(todayItems)
        val analytics = ScheduleEngine.computeAnalytics(activities, logs, todayEpoch)
        val focusDoneMin = trackable
            .filter { todayLogs[it.id]?.status == CompletionStatus.COMPLETED.name }
            .sumOf { it.durationMinutes }

        val summary = ScheduleEngine.buildDailySummary(
            completed = completedCount,
            missed = missed.size,
            total = trackable.size,
            streak = analytics.overallStreak,
            focusMinutesCompleted = focusDoneMin
        )

        MyDayUiState(
            isLoading = false,
            nowMillis = nowMillis,
            todayEpochDay = todayEpoch,
            todayDayIndex = todayIdx,
            currentMinute = currentMin,
            selectedWeekDayIndex = selectedDay,
            allActivities = activities,
            todayActivities = todayItems,
            todayLogMap = todayLogs,
            todayConflicts = conflicts,
            currentActivity = currentAct,
            nextActivity = nextAct,
            missedTodayActivities = missed,
            freeSlotsToday = freeSlots,
            completionPercent = pct,
            completedCount = completedCount,
            remainingCount = remainingCount,
            dailySummary = summary,
            analytics = analytics,
            settings = settings,
            deviceStatus = _deviceStatus.value,
            snackbarMessage = _snackbarMessage.value
        )
    }.combine(_deviceStatus) { state, device ->
        state.copy(deviceStatus = device)
    }.combine(_snackbarMessage) { state, message ->
        state.copy(snackbarMessage = message)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MyDayUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            syncSystemServices()
        }
        // Live 1-second clock tick for Dashboard digital clock
        viewModelScope.launch {
            while (true) {
                delay(1_000L)
                _nowMillis.value = System.currentTimeMillis()
            }
        }
    }

    fun refreshDeviceStatus() {
        _deviceStatus.value = SystemStatusHelper.checkStatus(app)
    }

    fun selectWeekDay(dayIndex: Int) {
        _selectedWeekDay.value = dayIndex.coerceIn(0, 6)
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    private fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun toggleActivityCompletion(activity: ActivityEntity, epochDay: Long = DateTimeUtils.todayEpochDay()) {
        viewModelScope.launch {
            val newStatus = repository.toggleCompletion(activity, epochDay)
            MyDayWidgetProvider.requestUpdate(app)
            if (newStatus == CompletionStatus.COMPLETED) {
                showMessage("Completed: ${activity.title}")
            }
        }
    }

    fun markActivityStatus(activity: ActivityEntity, status: CompletionStatus, epochDay: Long = DateTimeUtils.todayEpochDay()) {
        viewModelScope.launch {
            repository.setActivityStatus(activity, epochDay, status)
            MyDayWidgetProvider.requestUpdate(app)
            val label = when (status) {
                CompletionStatus.COMPLETED -> "Marked done"
                CompletionStatus.SKIPPED -> "Skipped for today"
                CompletionStatus.MISSED -> "Marked missed"
                CompletionStatus.PENDING -> "Reset to pending"
            }
            showMessage("$label: ${activity.title}")
        }
    }

    fun rescheduleToNextFreeSlot(activity: ActivityEntity) {
        viewModelScope.launch {
            val state = uiState.value
            val slot = ScheduleEngine.suggestRescheduleSlot(
                activity = activity,
                todayActivities = state.todayActivities,
                currentMinute = state.currentMinute
            )
            if (slot != null) {
                repository.rescheduleActivity(activity, slot.startMinute)
                syncSystemServices()
                val timeStr = DateTimeUtils.formatMinute(slot.startMinute, state.settings.use24HourFormat)
                showMessage("Moved \"${activity.title}\" to $timeStr")
            } else {
                showMessage("No open slot left today — try editing manually")
            }
        }
    }

    fun saveActivity(activity: ActivityEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveActivity(activity)
            syncSystemServices()
            showMessage(if (activity.id == 0L) "Added \"${activity.title}\"" else "Updated \"${activity.title}\"")
            onSaved()
        }
    }

    fun reorderActivities(reordered: List<ActivityEntity>) {
        viewModelScope.launch {
            repository.updateActivitiesOrder(reordered)
            syncSystemServices()
        }
    }

    fun deleteActivity(activity: ActivityEntity) {
        viewModelScope.launch {
            ReminderScheduler.cancelActivityReminder(app, activity.id)
            repository.deleteActivity(activity)
            syncSystemServices()
            showMessage("Deleted \"${activity.title}\"")
        }
    }

    fun copyDayTimetable(sourceDayIndex: Int, targetDays: Set<Int>, replaceTarget: Boolean) {
        if (targetDays.isEmpty()) return
        viewModelScope.launch {
            repository.copyDayToTargets(sourceDayIndex, targetDays, replaceTarget)
            syncSystemServices()
            showMessage("Copied ${DateTimeUtils.DAY_SHORT_LABELS[sourceDayIndex]} timetable to ${targetDays.size} day(s)")
        }
    }

    // Smart Daily Planner
    fun updatePlannerParams(transform: (PlannerParams) -> PlannerParams) {
        _plannerParams.value = transform(_plannerParams.value)
    }

    fun generateSmartPlan() {
        _generatedPlan.value = ScheduleEngine.generateSmartPlan(_plannerParams.value)
    }

    fun applyGeneratedPlan(replaceAll: Boolean) {
        val plan = _generatedPlan.value ?: return
        viewModelScope.launch {
            repository.applyGeneratedPlan(plan.activities, replaceAll)
            syncSystemServices()
            _generatedPlan.value = null
            showMessage(if (replaceAll) "Applied new smart timetable" else "Merged smart plan blocks")
        }
    }

    fun clearGeneratedPlan() {
        _generatedPlan.value = null
    }

    // Settings
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepo.setThemeMode(mode) }
    }

    fun setUse24Hour(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setUse24Hour(enabled)
            MyDayWidgetProvider.requestUpdate(app)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setNotificationsEnabled(enabled)
            syncSystemServices()
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setSoundEnabled(enabled) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setVibrationEnabled(enabled) }
    }

    fun setLockScreenVisible(visible: Boolean) {
        viewModelScope.launch { settingsRepo.setLockScreenDetailsVisible(visible) }
    }

    fun setDefaultReminderMinutes(minutes: Int) {
        viewModelScope.launch { settingsRepo.setDefaultReminderMinutes(minutes) }
    }

    fun setSnoozeDurationMinutes(minutes: Int) {
        viewModelScope.launch { settingsRepo.setSnoozeDurationMinutes(minutes) }
    }

    fun setDailySummaryEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setDailySummaryEnabled(enabled)
            syncSystemServices()
        }
    }

    fun setDailySummaryTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            settingsRepo.setDailySummaryTime(hour, minute)
            syncSystemServices()
        }
    }

    fun setLocalOnlyPrivacy(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setLocalOnlyPrivacyMode(enabled) }
    }

    fun dismissOxygenBanner() {
        viewModelScope.launch { settingsRepo.setOxygenBannerDismissed(true) }
    }

    fun sendTestNotification() {
        val s = uiState.value.settings
        ReminderReceiver.showTestNotificationIfPossible(app, s)
        showMessage("Test reminder sent")
    }

    // Backup & Export
    suspend fun buildBackupJson(): String {
        val activities = repository.getAllActivitiesOnce()
        val logs = repository.getAllLogsOnce()
        val notes = repository.getAllDailyNotesOnce()
        return BackupManager.toJson(activities, logs, notes)
    }

    suspend fun buildExportCsv(): String {
        val activities = repository.getAllActivitiesOnce()
        val use24 = settingsRepo.settingsFlow.first().use24HourFormat
        return BackupManager.toCsv(activities, use24)
    }

    fun restoreFromJson(json: String) {
        viewModelScope.launch {
            BackupManager.fromJson(json).onSuccess { payload ->
                repository.replaceFromBackup(payload.activities, payload.logs, payload.notes)
                syncSystemServices()
                showMessage("Restored ${payload.activities.size} activities from backup")
            }.onFailure {
                showMessage("Invalid backup file — restore cancelled")
            }
        }
    }

    fun shareTodaySchedule(context: Context) {
        val state = uiState.value
        val text = BackupManager.toShareText(
            activities = state.allActivities,
            dayIndex = state.todayDayIndex,
            use24Hour = state.settings.use24HourFormat
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "MyDay Timetable")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, "Share timetable").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    fun resetToDefaultTimetable() {
        viewModelScope.launch {
            repository.resetToDefaultTimetable()
            syncSystemServices()
            showMessage("Restored default editable timetable")
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            uiState.value.allActivities.forEach { ReminderScheduler.cancelActivityReminder(app, it.id) }
            repository.clearAllData()
            MyDayWidgetProvider.requestUpdate(app)
            showMessage("All local data cleared")
        }
    }

    private suspend fun syncSystemServices() {
        val activities = repository.getAllActivitiesOnce()
        val settings = settingsRepo.getSettingsOnce()
        ReminderScheduler.syncAllReminders(app, activities, settings)
        MyDayWidgetProvider.requestUpdate(app)
    }
}

private fun ReminderReceiver.Companion.showTestNotificationIfPossible(
    context: Context,
    settings: UserSettings
) {
    showTestReminder(
        context = context,
        use24Hour = settings.use24HourFormat,
        soundEnabled = settings.soundEnabled,
        vibrationEnabled = settings.vibrationEnabled
    )
}
