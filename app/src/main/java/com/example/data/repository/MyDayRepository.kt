package com.example.data.repository

import com.example.data.local.ActivityEntity
import com.example.data.local.ActivityLogEntity
import com.example.data.local.DailyNoteEntity
import com.example.data.local.MyDayDao
import com.example.data.local.SeedData
import com.example.data.model.CompletionStatus
import com.example.util.DateTimeUtils
import kotlinx.coroutines.flow.Flow

class MyDayRepository(private val dao: MyDayDao) {

    val allActivities: Flow<List<ActivityEntity>> = dao.observeAllActivities()
    val allLogs: Flow<List<ActivityLogEntity>> = dao.observeAllLogs()

    fun observeLogsForDay(epochDay: Long): Flow<List<ActivityLogEntity>> =
        dao.observeLogsForDay(epochDay)

    fun observeLogsInRange(fromEpochDay: Long, toEpochDay: Long): Flow<List<ActivityLogEntity>> =
        dao.observeLogsInRange(fromEpochDay, toEpochDay)

    fun observeDailyNote(epochDay: Long): Flow<DailyNoteEntity?> =
        dao.observeDailyNote(epochDay)

    suspend fun getAllActivitiesOnce(): List<ActivityEntity> = dao.getAllActivitiesOnce()
    suspend fun getActivityById(id: Long): ActivityEntity? = dao.getActivityById(id)
    suspend fun getAllLogsOnce(): List<ActivityLogEntity> = dao.getAllLogsOnce()
    suspend fun getLogsForDayOnce(epochDay: Long): List<ActivityLogEntity> =
        dao.getLogsForDayOnce(epochDay)
    suspend fun getAllDailyNotesOnce(): List<DailyNoteEntity> = dao.getAllDailyNotesOnce()

    suspend fun ensureSeeded() {
        if (dao.getActivityCount() == 0) {
            dao.insertActivities(SeedData.defaultActivities())
        }
    }

    suspend fun saveActivity(activity: ActivityEntity): Long {
        return if (activity.id == 0L) {
            dao.insertActivity(activity)
        } else {
            dao.updateActivity(activity)
            activity.id
        }
    }

    suspend fun updateActivitiesOrder(reordered: List<ActivityEntity>) {
        val updated = reordered.mapIndexed { index, entity -> entity.copy(sortOrder = index) }
        dao.updateActivities(updated)
    }

    suspend fun deleteActivity(activity: ActivityEntity) {
        dao.deleteActivity(activity)
    }

    suspend fun deleteActivityById(id: Long) {
        dao.deleteActivityById(id)
    }

    suspend fun toggleCompletion(activity: ActivityEntity, epochDay: Long): CompletionStatus {
        val existing = dao.getLog(activity.id, epochDay)
        return if (existing?.status == CompletionStatus.COMPLETED.name) {
            dao.deleteLog(activity.id, epochDay)
            CompletionStatus.PENDING
        } else {
            dao.upsertLog(
                ActivityLogEntity(
                    id = existing?.id ?: 0L,
                    activityId = activity.id,
                    dateEpochDay = epochDay,
                    status = CompletionStatus.COMPLETED.name,
                    completedAtMillis = System.currentTimeMillis(),
                    durationMinutes = activity.durationMinutes
                )
            )
            CompletionStatus.COMPLETED
        }
    }

    suspend fun setActivityStatus(
        activity: ActivityEntity,
        epochDay: Long,
        status: CompletionStatus
    ) {
        if (status == CompletionStatus.PENDING) {
            dao.deleteLog(activity.id, epochDay)
        } else {
            val existing = dao.getLog(activity.id, epochDay)
            dao.upsertLog(
                ActivityLogEntity(
                    id = existing?.id ?: 0L,
                    activityId = activity.id,
                    dateEpochDay = epochDay,
                    status = status.name,
                    completedAtMillis = System.currentTimeMillis(),
                    durationMinutes = activity.durationMinutes
                )
            )
        }
    }

    suspend fun rescheduleActivity(activity: ActivityEntity, newStartMinute: Int) {
        val duration = activity.durationMinutes
        val safeStart = ((newStartMinute % 1440) + 1440) % 1440
        val safeEnd = (safeStart + duration) % 1440
        dao.updateActivity(
            activity.copy(
                startMinuteOfDay = safeStart,
                endMinuteOfDay = safeEnd
            )
        )
    }

    suspend fun copyDayToTargets(
        sourceDayIndex: Int,
        targetDayIndices: Set<Int>,
        replaceTarget: Boolean
    ) {
        val all = dao.getAllActivitiesOnce()
        val sourceBit = DateTimeUtils.dayBit(sourceDayIndex)
        val sourceItems = all.filter { DateTimeUtils.isDaySelected(it.daysOfWeekMask, sourceDayIndex) }

        if (replaceTarget) {
            var targetMaskClear = 0
            targetDayIndices.forEach { targetMaskClear = targetMaskClear or DateTimeUtils.dayBit(it) }
            val updatedExisting = mutableListOf<ActivityEntity>()
            val toDelete = mutableListOf<ActivityEntity>()

            for (item in all) {
                val newMask = item.daysOfWeekMask and targetMaskClear.inv()
                if (newMask == item.daysOfWeekMask) continue
                if (newMask == 0) {
                    toDelete.add(item)
                } else {
                    updatedExisting.add(item.copy(daysOfWeekMask = newMask))
                }
            }
            if (updatedExisting.isNotEmpty()) dao.updateActivities(updatedExisting)
            toDelete.forEach { dao.deleteActivity(it) }
        }

        // Now add target day bits to matching source activities (refresh list first)
        val refreshed = dao.getAllActivitiesOnce()
        var targetMaskAdd = 0
        targetDayIndices.forEach { targetMaskAdd = targetMaskAdd or DateTimeUtils.dayBit(it) }

        val toUpdate = mutableListOf<ActivityEntity>()
        val toInsert = mutableListOf<ActivityEntity>()

        for (src in sourceItems) {
            val existingSame = refreshed.firstOrNull { it.id == src.id }
            if (existingSame != null) {
                toUpdate.add(existingSame.copy(daysOfWeekMask = existingSame.daysOfWeekMask or targetMaskAdd))
            } else {
                toInsert.add(
                    src.copy(
                        id = 0L,
                        daysOfWeekMask = targetMaskAdd or sourceBit
                    )
                )
            }
        }
        if (toUpdate.isNotEmpty()) dao.updateActivities(toUpdate)
        if (toInsert.isNotEmpty()) dao.insertActivities(toInsert)
    }

    suspend fun applyGeneratedPlan(newActivities: List<ActivityEntity>, replaceAll: Boolean) {
        if (replaceAll) {
            dao.clearAllActivities()
            dao.insertActivities(newActivities)
        } else {
            // Merge into existing days: strip the covered day mask from overlapping items? Better: insert cleanly.
            val currentMaxOrder = dao.getAllActivitiesOnce().maxOfOrNull { it.sortOrder } ?: 0
            dao.insertActivities(
                newActivities.mapIndexed { idx, entity ->
                    entity.copy(id = 0L, sortOrder = currentMaxOrder + idx + 1)
                }
            )
        }
    }

    suspend fun saveDailyNote(epochDay: Long, reflection: String, mood: String) {
        dao.upsertDailyNote(
            DailyNoteEntity(
                dateEpochDay = epochDay,
                reflection = reflection,
                mood = mood,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun resetToDefaultTimetable() {
        dao.clearAllActivities()
        dao.insertActivities(SeedData.defaultActivities())
    }

    suspend fun clearAllData() {
        dao.clearAllLogs()
        dao.clearAllDailyNotes()
        dao.clearAllActivities()
    }

    suspend fun replaceFromBackup(
        activities: List<ActivityEntity>,
        logs: List<ActivityLogEntity>,
        notes: List<DailyNoteEntity>
    ) {
        dao.clearAllLogs()
        dao.clearAllDailyNotes()
        dao.clearAllActivities()
        if (activities.isNotEmpty()) dao.insertActivities(activities)
        if (logs.isNotEmpty()) dao.insertLogs(logs)
        if (notes.isNotEmpty()) dao.insertDailyNotes(notes)
    }
}
