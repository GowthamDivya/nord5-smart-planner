package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.ActivityCategory
import com.example.data.model.Priority
import com.example.util.DateTimeUtils

@Entity(tableName = "activities")
data class ActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val notes: String = "",
    val category: String = ActivityCategory.ROUTINE.name,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val daysOfWeekMask: Int = DateTimeUtils.ALL_DAYS_MASK,
    val isRecurring: Boolean = true,
    val priority: String = Priority.MEDIUM.name,
    val reminderEnabled: Boolean = true,
    val reminderMinutesBefore: Int = 5,
    val sortOrder: Int = 0
) {
    val categoryEnum: ActivityCategory
        get() = ActivityCategory.fromName(category)

    val priorityEnum: Priority
        get() = Priority.fromName(priority)

    val isOvernight: Boolean
        get() = endMinuteOfDay <= startMinuteOfDay

    val durationMinutes: Int
        get() = DateTimeUtils.durationMinutes(startMinuteOfDay, endMinuteOfDay)
}

@Entity(
    tableName = "activity_logs",
    indices = [
        Index(value = ["activityId", "dateEpochDay"], unique = true),
        Index(value = ["dateEpochDay"])
    ]
)
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val activityId: Long,
    val dateEpochDay: Long,
    val status: String,
    val completedAtMillis: Long = System.currentTimeMillis(),
    val durationMinutes: Int = 0,
    val note: String = ""
)

@Entity(tableName = "daily_notes")
data class DailyNoteEntity(
    @PrimaryKey val dateEpochDay: Long,
    val reflection: String = "",
    val mood: String = "Focused",
    val updatedAtMillis: Long = System.currentTimeMillis()
)
