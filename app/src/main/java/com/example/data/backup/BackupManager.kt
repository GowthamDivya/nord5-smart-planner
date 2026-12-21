package com.example.data.backup

import com.example.data.local.ActivityEntity
import com.example.data.local.ActivityLogEntity
import com.example.data.local.DailyNoteEntity
import com.example.util.DateTimeUtils
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val activities: List<ActivityEntity>,
    val logs: List<ActivityLogEntity>,
    val notes: List<DailyNoteEntity>
)

object BackupManager {

    private const val BACKUP_VERSION = 1

    fun toJson(
        activities: List<ActivityEntity>,
        logs: List<ActivityLogEntity>,
        notes: List<DailyNoteEntity>
    ): String {
        val root = JSONObject()
        root.put("app", "MyDay")
        root.put("version", BACKUP_VERSION)
        root.put("exportedAtMillis", System.currentTimeMillis())

        val activitiesArr = JSONArray()
        activities.forEach { a ->
            activitiesArr.put(JSONObject().apply {
                put("id", a.id)
                put("title", a.title)
                put("notes", a.notes)
                put("category", a.category)
                put("startMinuteOfDay", a.startMinuteOfDay)
                put("endMinuteOfDay", a.endMinuteOfDay)
                put("daysOfWeekMask", a.daysOfWeekMask)
                put("isRecurring", a.isRecurring)
                put("priority", a.priority)
                put("reminderEnabled", a.reminderEnabled)
                put("reminderMinutesBefore", a.reminderMinutesBefore)
                put("sortOrder", a.sortOrder)
            })
        }
        root.put("activities", activitiesArr)

        val logsArr = JSONArray()
        logs.forEach { l ->
            logsArr.put(JSONObject().apply {
                put("id", l.id)
                put("activityId", l.activityId)
                put("dateEpochDay", l.dateEpochDay)
                put("status", l.status)
                put("completedAtMillis", l.completedAtMillis)
                put("durationMinutes", l.durationMinutes)
                put("note", l.note)
            })
        }
        root.put("logs", logsArr)

        val notesArr = JSONArray()
        notes.forEach { n ->
            notesArr.put(JSONObject().apply {
                put("dateEpochDay", n.dateEpochDay)
                put("reflection", n.reflection)
                put("mood", n.mood)
                put("updatedAtMillis", n.updatedAtMillis)
            })
        }
        root.put("dailyNotes", notesArr)

        return root.toString(2)
    }

    fun fromJson(json: String): Result<BackupPayload> = runCatching {
        val root = JSONObject(json)
        val activities = mutableListOf<ActivityEntity>()
        val activitiesArr = root.optJSONArray("activities") ?: JSONArray()
        for (i in 0 until activitiesArr.length()) {
            val o = activitiesArr.getJSONObject(i)
            activities.add(
                ActivityEntity(
                    id = o.optLong("id", 0L),
                    title = o.getString("title").trim().ifEmpty { "Activity" },
                    notes = o.optString("notes", ""),
                    category = o.optString("category", "ROUTINE"),
                    startMinuteOfDay = o.optInt("startMinuteOfDay", 480).coerceIn(0, 1439),
                    endMinuteOfDay = o.optInt("endMinuteOfDay", 540).coerceIn(0, 1439),
                    daysOfWeekMask = o.optInt("daysOfWeekMask", DateTimeUtils.ALL_DAYS_MASK)
                        .and(DateTimeUtils.ALL_DAYS_MASK),
                    isRecurring = o.optBoolean("isRecurring", true),
                    priority = o.optString("priority", "MEDIUM"),
                    reminderEnabled = o.optBoolean("reminderEnabled", true),
                    reminderMinutesBefore = o.optInt("reminderMinutesBefore", 5).coerceIn(0, 60),
                    sortOrder = o.optInt("sortOrder", i)
                )
            )
        }

        val logs = mutableListOf<ActivityLogEntity>()
        val logsArr = root.optJSONArray("logs") ?: JSONArray()
        for (i in 0 until logsArr.length()) {
            val o = logsArr.getJSONObject(i)
            logs.add(
                ActivityLogEntity(
                    id = o.optLong("id", 0L),
                    activityId = o.getLong("activityId"),
                    dateEpochDay = o.getLong("dateEpochDay"),
                    status = o.optString("status", "COMPLETED"),
                    completedAtMillis = o.optLong("completedAtMillis", System.currentTimeMillis()),
                    durationMinutes = o.optInt("durationMinutes", 0),
                    note = o.optString("note", "")
                )
            )
        }

        val notes = mutableListOf<DailyNoteEntity>()
        val notesArr = root.optJSONArray("dailyNotes") ?: JSONArray()
        for (i in 0 until notesArr.length()) {
            val o = notesArr.getJSONObject(i)
            notes.add(
                DailyNoteEntity(
                    dateEpochDay = o.getLong("dateEpochDay"),
                    reflection = o.optString("reflection", ""),
                    mood = o.optString("mood", "Focused"),
                    updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
                )
            )
        }

        BackupPayload(activities = activities, logs = logs, notes = notes)
    }

    fun toCsv(activities: List<ActivityEntity>, use24Hour: Boolean): String {
        val sb = StringBuilder()
        sb.appendLine("Title,Category,Start Time,End Time,Duration (min),Days,Priority,Recurring,Reminder (min before),Notes")
        activities.sortedWith(compareBy({ it.startMinuteOfDay }, { it.sortOrder })).forEach { a ->
            sb.append(csvEscape(a.title)).append(',')
            sb.append(csvEscape(a.categoryEnum.label)).append(',')
            sb.append(csvEscape(DateTimeUtils.formatMinute(a.startMinuteOfDay, use24Hour))).append(',')
            sb.append(csvEscape(DateTimeUtils.formatMinute(a.endMinuteOfDay, use24Hour))).append(',')
            sb.append(a.durationMinutes).append(',')
            sb.append(csvEscape(DateTimeUtils.formatDaysMask(a.daysOfWeekMask))).append(',')
            sb.append(csvEscape(a.priorityEnum.label)).append(',')
            sb.append(if (a.isRecurring) "Yes" else "No").append(',')
            sb.append(if (a.reminderEnabled) a.reminderMinutesBefore.toString() else "Off").append(',')
            sb.appendLine(csvEscape(a.notes))
        }
        return sb.toString()
    }

    fun toShareText(
        activities: List<ActivityEntity>,
        dayIndex: Int,
        use24Hour: Boolean
    ): String {
        val dayName = DateTimeUtils.DAY_FULL_LABELS.getOrElse(dayIndex) { "Today" }
        val dayItems = activities
            .filter { DateTimeUtils.isDaySelected(it.daysOfWeekMask, dayIndex) }
            .sortedBy { it.startMinuteOfDay }
        val sb = StringBuilder()
        sb.appendLine("MyDay Timetable – $dayName")
        sb.appendLine("────────────────────────")
        dayItems.forEach { a ->
            val range = DateTimeUtils.formatTimeRange(a.startMinuteOfDay, a.endMinuteOfDay, use24Hour)
            sb.appendLine("$range  •  ${a.title} (${a.categoryEnum.label})")
        }
        if (dayItems.isEmpty()) {
            sb.appendLine("No activities scheduled.")
        }
        return sb.toString().trim()
    }

    private fun csvEscape(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }
}
