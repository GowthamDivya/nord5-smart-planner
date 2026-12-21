package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MyDayDao {

    // Activities
    @Query("SELECT * FROM activities ORDER BY startMinuteOfDay ASC, sortOrder ASC, id ASC")
    fun observeAllActivities(): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activities ORDER BY startMinuteOfDay ASC, sortOrder ASC, id ASC")
    suspend fun getAllActivitiesOnce(): List<ActivityEntity>

    @Query("SELECT * FROM activities WHERE id = :id LIMIT 1")
    suspend fun getActivityById(id: Long): ActivityEntity?

    @Query("SELECT COUNT(*) FROM activities")
    suspend fun getActivityCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: ActivityEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivities(activities: List<ActivityEntity>)

    @Update
    suspend fun updateActivity(activity: ActivityEntity)

    @Update
    suspend fun updateActivities(activities: List<ActivityEntity>)

    @Delete
    suspend fun deleteActivity(activity: ActivityEntity)

    @Query("DELETE FROM activities WHERE id = :id")
    suspend fun deleteActivityById(id: Long)

    @Query("DELETE FROM activities")
    suspend fun clearAllActivities()

    // Logs
    @Query("SELECT * FROM activity_logs ORDER BY dateEpochDay DESC, completedAtMillis DESC")
    fun observeAllLogs(): Flow<List<ActivityLogEntity>>

    @Query("SELECT * FROM activity_logs WHERE dateEpochDay = :epochDay")
    fun observeLogsForDay(epochDay: Long): Flow<List<ActivityLogEntity>>

    @Query("SELECT * FROM activity_logs WHERE dateEpochDay >= :fromEpochDay AND dateEpochDay <= :toEpochDay")
    fun observeLogsInRange(fromEpochDay: Long, toEpochDay: Long): Flow<List<ActivityLogEntity>>

    @Query("SELECT * FROM activity_logs WHERE activityId = :activityId AND dateEpochDay = :epochDay LIMIT 1")
    suspend fun getLog(activityId: Long, epochDay: Long): ActivityLogEntity?

    @Query("SELECT * FROM activity_logs WHERE dateEpochDay = :epochDay")
    suspend fun getLogsForDayOnce(epochDay: Long): List<ActivityLogEntity>

    @Query("SELECT * FROM activity_logs")
    suspend fun getAllLogsOnce(): List<ActivityLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: ActivityLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(logs: List<ActivityLogEntity>)

    @Query("DELETE FROM activity_logs WHERE activityId = :activityId AND dateEpochDay = :epochDay")
    suspend fun deleteLog(activityId: Long, epochDay: Long)

    @Query("DELETE FROM activity_logs")
    suspend fun clearAllLogs()

    // Daily notes
    @Query("SELECT * FROM daily_notes")
    suspend fun getAllDailyNotesOnce(): List<DailyNoteEntity>

    @Query("SELECT * FROM daily_notes WHERE dateEpochDay = :epochDay LIMIT 1")
    fun observeDailyNote(epochDay: Long): Flow<DailyNoteEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyNote(note: DailyNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyNotes(notes: List<DailyNoteEntity>)

    @Query("DELETE FROM daily_notes")
    suspend fun clearAllDailyNotes()
}
