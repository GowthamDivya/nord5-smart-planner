package com.example.domain

import com.example.data.local.ActivityEntity
import com.example.data.local.ActivityLogEntity
import com.example.data.model.ActivityCategory
import com.example.data.model.CompletionStatus
import com.example.data.model.Priority
import com.example.util.DateTimeUtils

data class TimeSlot(val startMinute: Int, val endMinute: Int) {
    val durationMinutes: Int get() = (endMinute - startMinute).coerceAtLeast(0)
}

data class ScheduleConflict(
    val first: ActivityEntity,
    val second: ActivityEntity,
    val overlapMinutes: Int
)

data class PlannerParams(
    val wakeMinute: Int = 6 * 60,
    val sleepMinute: Int = 22 * 60 + 30,
    val workEnabled: Boolean = true,
    val workStartMinute: Int = 9 * 60,
    val workEndMinute: Int = 18 * 60,
    val lunchDurationMin: Int = 60,
    val exerciseDurationMin: Int = 45,
    val learningDurationMin: Int = 60,
    val learningTitle: String = "Java and DSA learning",
    val familyDurationMin: Int = 90,
    val personalGoalDurationMin: Int = 60,
    val personalGoalTitle: String = "Personal development",
    val targetDaysMask: Int = DateTimeUtils.ALL_DAYS_MASK,
    val weekendWorkOff: Boolean = true
)

data class GeneratedPlan(
    val activities: List<ActivityEntity>,
    val freeSlots: List<TimeSlot>,
    val warnings: List<String>,
    val totalScheduledMinutes: Int,
    val totalAwakeMinutes: Int
)

data class DayStatPoint(
    val epochDay: Long,
    val label: String,
    val completed: Int,
    val missed: Int,
    val scheduled: Int
) {
    val rate: Float
        get() = if (scheduled <= 0) 0f else (completed.toFloat() / scheduled.toFloat()).coerceIn(0f, 1f)
}

data class CategoryBreakdown(
    val category: ActivityCategory,
    val minutesPerDay: Int,
    val share: Float
)

data class ActivityStreakItem(
    val activity: ActivityEntity,
    val currentStreak: Int,
    val bestStreak: Int
)

data class AnalyticsSnapshot(
    val dailyCompletionRate: Float,
    val weeklyProductivityRate: Float,
    val monthlyConsistencyRate: Float,
    val completedToday: Int,
    val missedToday: Int,
    val pendingToday: Int,
    val completedLast30: Int,
    val missedLast30: Int,
    val skippedLast30: Int,
    val overallStreak: Int,
    val bestStreak: Int,
    val weeklySeries: List<DayStatPoint>,
    val monthlyHeatmap: List<DayStatPoint>,
    val categoryBreakdown: List<CategoryBreakdown>,
    val topHabitStreaks: List<ActivityStreakItem>,
    val totalScheduledMinutesPerDay: Int
)

data class DailySummary(
    val headline: String,
    val message: String,
    val focusMinutesCompleted: Int,
    val completionPercent: Int
)

object ScheduleEngine {

    /**
     * Converts an activity into non-wrapping minute intervals within [0, 1440) for overlap checks.
     */
    private fun toDayIntervals(activity: ActivityEntity): List<IntRange> {
        return if (activity.endMinuteOfDay > activity.startMinuteOfDay) {
            listOf(activity.startMinuteOfDay until activity.endMinuteOfDay)
        } else if (activity.endMinuteOfDay < activity.startMinuteOfDay) {
            // Overnight: split into evening segment and early morning segment
            val list = mutableListOf<IntRange>()
            if (activity.startMinuteOfDay < 1440) list.add(activity.startMinuteOfDay until 1440)
            if (activity.endMinuteOfDay > 0) list.add(0 until activity.endMinuteOfDay)
            list
        } else {
            listOf(activity.startMinuteOfDay until (activity.startMinuteOfDay + 15).coerceAtMost(1440))
        }
    }

    fun activitiesForDay(all: List<ActivityEntity>, dayIndex: Int): List<ActivityEntity> {
        return all
            .filter { DateTimeUtils.isDaySelected(it.daysOfWeekMask, dayIndex) }
            .sortedWith(compareBy({ it.startMinuteOfDay }, { it.sortOrder }, { it.id }))
    }

    fun overlapMinutes(a: ActivityEntity, b: ActivityEntity): Int {
        val intervalsA = toDayIntervals(a)
        val intervalsB = toDayIntervals(b)
        var total = 0
        for (ra in intervalsA) {
            for (rb in intervalsB) {
                val start = maxOf(ra.first, rb.first)
                val end = minOf(ra.last + 1, rb.last + 1)
                if (end > start) total += (end - start)
            }
        }
        return total
    }

    fun detectOverlaps(activitiesForSingleDay: List<ActivityEntity>): List<ScheduleConflict> {
        val conflicts = mutableListOf<ScheduleConflict>()
        for (i in activitiesForSingleDay.indices) {
            for (j in i + 1 until activitiesForSingleDay.size) {
                val a = activitiesForSingleDay[i]
                val b = activitiesForSingleDay[j]
                val overlap = overlapMinutes(a, b)
                if (overlap > 0) {
                    conflicts.add(ScheduleConflict(a, b, overlap))
                }
            }
        }
        return conflicts
    }

    fun findConflictingIds(activitiesForSingleDay: List<ActivityEntity>): Set<Long> {
        val ids = mutableSetOf<Long>()
        detectOverlaps(activitiesForSingleDay).forEach {
            ids.add(it.first.id)
            ids.add(it.second.id)
        }
        return ids
    }

    fun findFreeSlots(
        activitiesForSingleDay: List<ActivityEntity>,
        windowStart: Int = 6 * 60,
        windowEnd: Int = 22 * 60 + 30,
        minSlotMinutes: Int = 15
    ): List<TimeSlot> {
        if (windowEnd <= windowStart) return emptyList()
        val occupied = mutableListOf<Pair<Int, Int>>()
        activitiesForSingleDay.forEach { act ->
            toDayIntervals(act).forEach { range ->
                val s = maxOf(range.first, windowStart)
                val e = minOf(range.last + 1, windowEnd)
                if (e > s) occupied.add(s to e)
            }
        }
        if (occupied.isEmpty()) return listOf(TimeSlot(windowStart, windowEnd))

        occupied.sortBy { it.first }
        val merged = mutableListOf<Pair<Int, Int>>()
        for (pair in occupied) {
            if (merged.isEmpty() || pair.first > merged.last().second) {
                merged.add(pair)
            } else {
                val last = merged.removeAt(merged.lastIndex)
                merged.add(last.first to maxOf(last.second, pair.second))
            }
        }

        val free = mutableListOf<TimeSlot>()
        var cursor = windowStart
        for ((s, e) in merged) {
            if (s - cursor >= minSlotMinutes) {
                free.add(TimeSlot(cursor, s))
            }
            cursor = maxOf(cursor, e)
        }
        if (windowEnd - cursor >= minSlotMinutes) {
            free.add(TimeSlot(cursor, windowEnd))
        }
        return free
    }

    fun suggestRescheduleSlot(
        activity: ActivityEntity,
        todayActivities: List<ActivityEntity>,
        currentMinute: Int
    ): TimeSlot? {
        val others = todayActivities.filter { it.id != activity.id }
        val searchStart = ((currentMinute + 15) / 15) * 15
        val slots = findFreeSlots(
            others,
            windowStart = searchStart.coerceIn(0, 23 * 60),
            windowEnd = 23 * 60 + 30,
            minSlotMinutes = activity.durationMinutes.coerceIn(15, 120)
        )
        val firstFit = slots.firstOrNull() ?: return null
        val end = (firstFit.startMinute + activity.durationMinutes.coerceAtMost(firstFit.durationMinutes))
            .coerceAtMost(1439)
        return TimeSlot(firstFit.startMinute, end)
    }

    /**
     * Generates a balanced, conflict-free daily timetable from the user's preferences.
     */
    fun generateSmartPlan(params: PlannerParams): GeneratedPlan {
        val warnings = mutableListOf<String>()
        val items = mutableListOf<ActivityEntity>()
        var sort = 0
        val mask = if (params.targetDaysMask == 0) DateTimeUtils.ALL_DAYS_MASK else params.targetDaysMask
        val workMask = if (params.weekendWorkOff) {
            mask and DateTimeUtils.WEEKDAYS_MASK
        } else {
            mask
        }

        val wake = params.wakeMinute.coerceIn(4 * 60, 11 * 60)
        val sleep = params.sleepMinute.coerceIn(20 * 60, 23 * 60 + 50)
        val awakeMinutes = (sleep - wake).coerceAtLeast(60)

        fun addBlock(
            title: String,
            notes: String,
            category: ActivityCategory,
            start: Int,
            end: Int,
            daysMask: Int = mask,
            priority: Priority = Priority.MEDIUM,
            reminder: Boolean = true,
            leadMin: Int = 5
        ) {
            val s = start.coerceIn(0, 1439)
            val e = end.coerceIn(0, 1439)
            if (daysMask == 0) return
            items.add(
                ActivityEntity(
                    title = title,
                    notes = notes,
                    category = category.name,
                    startMinuteOfDay = s,
                    endMinuteOfDay = e,
                    daysOfWeekMask = daysMask,
                    isRecurring = true,
                    priority = priority.name,
                    reminderEnabled = reminder,
                    reminderMinutesBefore = leadMin,
                    sortOrder = sort++
                )
            )
        }

        // Morning foundation
        var cursor = wake
        addBlock(
            title = "Wake up",
            notes = "Hydrate and get natural sunlight.",
            category = ActivityCategory.ROUTINE,
            start = cursor,
            end = cursor + 15,
            priority = Priority.HIGH,
            leadMin = 0
        )
        cursor += 15

        addBlock(
            title = "Morning routine",
            notes = "Freshen up and plan your top 3 priorities.",
            category = ActivityCategory.ROUTINE,
            start = cursor,
            end = cursor + 30,
            priority = Priority.MEDIUM
        )
        cursor += 30

        if (params.exerciseDurationMin > 0) {
            addBlock(
                title = "Exercise",
                notes = "Auto-scheduled energy boost before work.",
                category = ActivityCategory.HEALTH,
                start = cursor,
                end = cursor + params.exerciseDurationMin,
                priority = Priority.HIGH
            )
            cursor += params.exerciseDurationMin
        }

        // Breakfast & family before work
        val workStart = if (params.workEnabled) params.workStartMinute.coerceIn(cursor + 15, 13 * 60) else cursor + 60
        if (params.workEnabled && params.workStartMinute < cursor) {
            warnings.add("Morning routine overlapped your work start; adjusted breakfast & work flow.")
        }

        val morningFamilyTarget = (params.familyDurationMin / 3).coerceIn(30, 90)
        val breakfastEnd = if (params.workEnabled) minOf(workStart, cursor + morningFamilyTarget) else cursor + morningFamilyTarget
        if (breakfastEnd - cursor >= 15) {
            addBlock(
                title = "Family and breakfast",
                notes = "Start the day calm and connected.",
                category = ActivityCategory.FAMILY,
                start = cursor,
                end = breakfastEnd,
                priority = Priority.MEDIUM
            )
            cursor = breakfastEnd
        }

        // Work block split with lunch
        if (params.workEnabled && workMask != 0) {
            val actualWorkStart = maxOf(cursor, workStart)
            val actualWorkEnd = params.workEndMinute.coerceIn(actualWorkStart + 120, sleep - 90)
            val midpoint = 13 * 60 // target 1:00 PM lunch
            val lunchStart = midpoint.coerceIn(actualWorkStart + 60, actualWorkEnd - params.lunchDurationMin - 60)
            val lunchEnd = (lunchStart + params.lunchDurationMin).coerceAtMost(actualWorkEnd - 30)

            addBlock(
                title = "Work (Deep focus)",
                notes = "Protect this block for high-leverage deliverables.",
                category = ActivityCategory.WORK,
                start = actualWorkStart,
                end = lunchStart,
                daysMask = workMask,
                priority = Priority.HIGH
            )

            addBlock(
                title = "Lunch break",
                notes = "Eat away from your desk and reset.",
                category = ActivityCategory.FAMILY,
                start = lunchStart,
                end = lunchEnd,
                daysMask = mask,
                priority = Priority.MEDIUM
            )

            addBlock(
                title = "Work (Afternoon)",
                notes = "Meetings, reviews, and closing daily loops.",
                category = ActivityCategory.WORK,
                start = lunchEnd,
                end = actualWorkEnd,
                daysMask = workMask,
                priority = Priority.HIGH
            )
            cursor = actualWorkEnd
        } else {
            val lunchStart = (13 * 60).coerceIn(cursor + 30, sleep - 180)
            addBlock(
                title = "Lunch break",
                notes = "Midday meal and screen break.",
                category = ActivityCategory.FAMILY,
                start = lunchStart,
                end = lunchStart + params.lunchDurationMin,
                priority = Priority.MEDIUM
            )
            cursor = lunchStart + params.lunchDurationMin
        }

        // Evening wind-down reservation
        val prepSleepStart = (sleep - 30).coerceAtLeast(cursor + 15)

        // Evening family time
        val remainingFamily = (params.familyDurationMin - (breakfastEnd - (wake + 45 + params.exerciseDurationMin)))
            .coerceAtLeast(if (params.familyDurationMin > 0) 45 else 0)
        if (remainingFamily >= 15 && cursor + remainingFamily <= prepSleepStart) {
            addBlock(
                title = "Family time",
                notes = "Unplugged evening time and dinner.",
                category = ActivityCategory.FAMILY,
                start = cursor,
                end = cursor + remainingFamily,
                priority = Priority.HIGH
            )
            cursor += remainingFamily
        } else if (remainingFamily >= 15 && cursor < prepSleepStart) {
            warnings.add("Limited evening hours: trimmed family block to fit sleep schedule.")
            addBlock(
                title = "Family time",
                notes = "Shortened to protect your bedtime.",
                category = ActivityCategory.FAMILY,
                start = cursor,
                end = prepSleepStart,
                priority = Priority.HIGH
            )
            cursor = prepSleepStart
        }

        // Learning hours (e.g. Java and DSA)
        if (params.learningDurationMin >= 15) {
            if (cursor + params.learningDurationMin <= prepSleepStart) {
                addBlock(
                    title = params.learningTitle.ifBlank { "Learning & Study" },
                    notes = "Focused deliberate practice — keep notifications muted.",
                    category = ActivityCategory.LEARNING,
                    start = cursor,
                    end = cursor + params.learningDurationMin,
                    priority = Priority.HIGH,
                    leadMin = 10
                )
                cursor += params.learningDurationMin
            } else {
                val available = prepSleepStart - cursor
                if (available >= 20) {
                    addBlock(
                        title = params.learningTitle.ifBlank { "Learning & Study" },
                        notes = "Fitted into available evening window.",
                        category = ActivityCategory.LEARNING,
                        start = cursor,
                        end = prepSleepStart,
                        priority = Priority.HIGH,
                        leadMin = 10
                    )
                    cursor = prepSleepStart
                    warnings.add("Learning block trimmed to ${available}m to avoid pushing past sleep time.")
                } else {
                    warnings.add("Not enough evening hours for learning — try extending awake hours or shortening work.")
                }
            }
        }

        // Personal goals
        if (params.personalGoalDurationMin >= 15) {
            if (cursor + params.personalGoalDurationMin <= prepSleepStart) {
                addBlock(
                    title = params.personalGoalTitle.ifBlank { "Personal development" },
                    notes = "Reading, reflection, or creative growth.",
                    category = ActivityCategory.PERSONAL,
                    start = cursor,
                    end = cursor + params.personalGoalDurationMin,
                    priority = Priority.MEDIUM
                )
                cursor += params.personalGoalDurationMin
            } else {
                val available = prepSleepStart - cursor
                if (available >= 20) {
                    addBlock(
                        title = params.personalGoalTitle.ifBlank { "Personal development" },
                        notes = "Adjusted to fit before bedtime wind-down.",
                        category = ActivityCategory.PERSONAL,
                        start = cursor,
                        end = prepSleepStart,
                        priority = Priority.MEDIUM
                    )
                    warnings.add("Personal development trimmed to ${available}m to preserve sleep.")
                } else {
                    warnings.add("Your day is fully booked — personal goals didn't fit without overlapping sleep.")
                }
            }
        }

        // Sleep preparation + Sleep
        addBlock(
            title = "Prepare for sleep",
            notes = "Dim display, review tomorrow's timetable, activate Bedtime mode.",
            category = ActivityCategory.REST,
            start = prepSleepStart,
            end = sleep,
            priority = Priority.MEDIUM
        )

        addBlock(
            title = "Sleep",
            notes = "Target ${DateTimeUtils.formatDuration(DateTimeUtils.durationMinutes(sleep, wake))} of rest.",
            category = ActivityCategory.REST,
            start = sleep,
            end = wake,
            priority = Priority.HIGH,
            reminder = false,
            leadMin = 0
        )

        val weekdayPlan = activitiesForDay(items, 0)
        val freeSlots = findFreeSlots(weekdayPlan, windowStart = wake, windowEnd = sleep, minSlotMinutes = 15)
        val scheduledMinutes = weekdayPlan
            .filter { it.categoryEnum != ActivityCategory.REST || it.title != "Sleep" }
            .sumOf { it.durationMinutes }

        return GeneratedPlan(
            activities = items,
            freeSlots = freeSlots,
            warnings = warnings,
            totalScheduledMinutes = scheduledMinutes,
            totalAwakeMinutes = awakeMinutes
        )
    }

    fun isActivityActiveNow(activity: ActivityEntity, currentMinute: Int): Boolean {
        return if (activity.endMinuteOfDay > activity.startMinuteOfDay) {
            currentMinute in activity.startMinuteOfDay until activity.endMinuteOfDay
        } else {
            currentMinute >= activity.startMinuteOfDay || currentMinute < activity.endMinuteOfDay
        }
    }

    fun progressThroughActivity(activity: ActivityEntity, currentMinute: Int): Float {
        if (!isActivityActiveNow(activity, currentMinute)) return 0f
        val elapsed = if (currentMinute >= activity.startMinuteOfDay) {
            currentMinute - activity.startMinuteOfDay
        } else {
            (1440 - activity.startMinuteOfDay) + currentMinute
        }
        return (elapsed.toFloat() / activity.durationMinutes.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    }

    fun isActivityMissed(
        activity: ActivityEntity,
        status: CompletionStatus,
        currentMinute: Int
    ): Boolean {
        if (status == CompletionStatus.COMPLETED || status == CompletionStatus.SKIPPED) return false
        if (status == CompletionStatus.MISSED) return true
        // Exclude overnight sleep block from daytime missed recovery
        if (activity.isOvernight) return false
        return currentMinute >= activity.endMinuteOfDay
    }

    fun computeAnalytics(
        activities: List<ActivityEntity>,
        logs: List<ActivityLogEntity>,
        todayEpochDay: Long = DateTimeUtils.todayEpochDay()
    ): AnalyticsSnapshot {
        val logMap = logs.associateBy { it.activityId to it.dateEpochDay }
        val todayDayIndex = DateTimeUtils.epochDayToDayIndex(todayEpochDay)
        val todayActs = activitiesForDay(activities, todayDayIndex).filterNot { it.isOvernight && it.categoryEnum == ActivityCategory.REST }

        var completedToday = 0
        var missedToday = 0
        var pendingToday = 0
        val currentMin = DateTimeUtils.currentMinuteOfDay()

        todayActs.forEach { act ->
            val st = CompletionStatus.fromName(logMap[act.id to todayEpochDay]?.status ?: "PENDING")
            when {
                st == CompletionStatus.COMPLETED -> completedToday++
                st == CompletionStatus.MISSED || isActivityMissed(act, st, currentMin) -> missedToday++
                st == CompletionStatus.PENDING -> pendingToday++
            }
        }
        val dailyRate = if (todayActs.isEmpty()) 0f else completedToday.toFloat() / todayActs.size.toFloat()

        // Build 30-day series
        val monthly = mutableListOf<DayStatPoint>()
        var completedLast30 = 0
        var missedLast30 = 0
        var skippedLast30 = 0

        for (daysAgo in 29 downTo 0) {
            val epochDay = todayEpochDay - daysAgo
            val dayIdx = DateTimeUtils.epochDayToDayIndex(epochDay)
            val scheduledActs = activitiesForDay(activities, dayIdx)
                .filterNot { it.isOvernight && it.categoryEnum == ActivityCategory.REST }
            var c = 0
            var m = 0
            scheduledActs.forEach { act ->
                val st = CompletionStatus.fromName(logMap[act.id to epochDay]?.status ?: "PENDING")
                when (st) {
                    CompletionStatus.COMPLETED -> {
                        c++
                        completedLast30++
                    }
                    CompletionStatus.MISSED -> {
                        m++
                        missedLast30++
                    }
                    CompletionStatus.SKIPPED -> {
                        skippedLast30++
                    }
                    CompletionStatus.PENDING -> {
                        if (daysAgo > 0 && logs.any { it.dateEpochDay == epochDay }) {
                            m++
                            missedLast30++
                        } else if (daysAgo == 0 && isActivityMissed(act, st, currentMin)) {
                            m++
                        }
                    }
                }
            }
            monthly.add(
                DayStatPoint(
                    epochDay = epochDay,
                    label = DateTimeUtils.DAY_INITIALS[dayIdx],
                    completed = c,
                    missed = m,
                    scheduled = scheduledActs.size
                )
            )
        }

        val weekly = monthly.takeLast(7)
        val weeklyScheduled = weekly.sumOf { it.scheduled }
        val weeklyCompleted = weekly.sumOf { it.completed }
        val weeklyRate = if (weeklyScheduled == 0) 0f else weeklyCompleted.toFloat() / weeklyScheduled.toFloat()

        val activeMonthlyDays = monthly.filter { it.completed > 0 || it.missed > 0 }
        val monthlyRate = if (activeMonthlyDays.isEmpty()) 0f else {
            activeMonthlyDays.map { it.rate }.average().toFloat()
        }

        // Overall streak: consecutive days with >= 1 completed activity
        var currentStreak = 0
        var bestStreak = 0
        var running = 0
        val hasTodayCompletion = (monthly.lastOrNull()?.completed ?: 0) > 0
        for (point in monthly) {
            if (point.completed > 0) {
                running++
                if (running > bestStreak) bestStreak = running
            } else if (point.epochDay < todayEpochDay) {
                running = 0
            }
        }
        currentStreak = if (hasTodayCompletion) running else {
            var s = 0
            for (i in monthly.size - 2 downTo 0) {
                if (monthly[i].completed > 0) s++ else break
            }
            s
        }

        // Category breakdown across today's schedule (average per day across full week)
        val categoryMinutes = mutableMapOf<ActivityCategory, Int>()
        for (d in 0..6) {
            activitiesForDay(activities, d).forEach { act ->
                val cat = act.categoryEnum
                categoryMinutes[cat] = (categoryMinutes[cat] ?: 0) + act.durationMinutes
            }
        }
        val avgMinutesByCat = categoryMinutes.mapValues { it.value / 7 }
        val totalAvg = avgMinutesByCat.values.sum().coerceAtLeast(1)
        val breakdown = avgMinutesByCat
            .filter { it.value > 0 }
            .entries
            .sortedByDescending { it.value }
            .map { (cat, mins) ->
                CategoryBreakdown(
                    category = cat,
                    minutesPerDay = mins,
                    share = mins.toFloat() / totalAvg.toFloat()
                )
            }

        // Per-activity habit streaks
        val habitStreaks = activities
            .filter { it.isRecurring && it.title != "Sleep" }
            .map { act ->
                var cur = 0
                var best = 0
                var run = 0
                for (daysAgo in 29 downTo 0) {
                    val epochDay = todayEpochDay - daysAgo
                    val dayIdx = DateTimeUtils.epochDayToDayIndex(epochDay)
                    if (!DateTimeUtils.isDaySelected(act.daysOfWeekMask, dayIdx)) continue
                    val done = logMap[act.id to epochDay]?.status == CompletionStatus.COMPLETED.name
                    if (done) {
                        run++
                        if (run > best) best = run
                    } else if (epochDay < todayEpochDay) {
                        run = 0
                    }
                }
                cur = run
                ActivityStreakItem(act, cur, best)
            }
            .sortedWith(compareByDescending<ActivityStreakItem> { it.currentStreak }.thenByDescending { it.bestStreak })
            .take(5)

        return AnalyticsSnapshot(
            dailyCompletionRate = dailyRate,
            weeklyProductivityRate = weeklyRate,
            monthlyConsistencyRate = monthlyRate,
            completedToday = completedToday,
            missedToday = missedToday,
            pendingToday = pendingToday,
            completedLast30 = completedLast30,
            missedLast30 = missedLast30,
            skippedLast30 = skippedLast30,
            overallStreak = currentStreak,
            bestStreak = bestStreak,
            weeklySeries = weekly,
            monthlyHeatmap = monthly,
            categoryBreakdown = breakdown,
            topHabitStreaks = habitStreaks,
            totalScheduledMinutesPerDay = todayActs.sumOf { it.durationMinutes }
        )
    }

    fun buildDailySummary(
        completed: Int,
        missed: Int,
        total: Int,
        streak: Int,
        focusMinutesCompleted: Int
    ): DailySummary {
        val percent = if (total == 0) 0 else ((completed * 100f) / total).toInt().coerceIn(0, 100)
        return when {
            total == 0 -> DailySummary(
                headline = "A blank canvas awaits",
                message = "Add a few time blocks or let the Smart Planner structure your day.",
                focusMinutesCompleted = 0,
                completionPercent = 0
            )
            percent >= 85 -> DailySummary(
                headline = "Peak consistency!",
                message = "You completed $completed of $total blocks (${DateTimeUtils.formatDuration(focusMinutesCompleted)} logged). Streak: $streak day${if (streak == 1) "" else "s"}.",
                focusMinutesCompleted = focusMinutesCompleted,
                completionPercent = percent
            )
            percent >= 50 -> DailySummary(
                headline = "Strong momentum",
                message = "Over halfway there — $completed done, ${total - completed} left. Protect your evening focus block to finish strong.",
                focusMinutesCompleted = focusMinutesCompleted,
                completionPercent = percent
            )
            completed > 0 -> DailySummary(
                headline = "Great start today",
                message = "Every completed block builds consistency. ${if (missed > 0) "Reschedule $missed missed block(s) into a free slot." else "Keep moving one block at a time."}",
                focusMinutesCompleted = focusMinutesCompleted,
                completionPercent = percent
            )
            else -> DailySummary(
                headline = "Ready to own your day",
                message = "Tap the check circle on your first block to kick off your daily streak.",
                focusMinutesCompleted = 0,
                completionPercent = 0
            )
        }
    }
}
