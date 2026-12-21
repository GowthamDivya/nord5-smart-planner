package com.example

import com.example.data.backup.BackupManager
import com.example.data.local.ActivityEntity
import com.example.data.local.SeedData
import com.example.domain.PlannerParams
import com.example.domain.ScheduleEngine
import com.example.util.DateTimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleEngineTest {

    @Test
    fun `seed timetable contains 12 non-overlapping activities`() {
        val seed = SeedData.defaultActivities()
        assertEquals(12, seed.size)
        val weekdayItems = ScheduleEngine.activitiesForDay(seed, 0)
        val conflicts = ScheduleEngine.detectOverlaps(weekdayItems)
        assertTrue("Expected zero overlaps in default timetable, found $conflicts", conflicts.isEmpty())
    }

    @Test
    fun `overlap detection flags conflicting activities`() {
        val a = ActivityEntity(id = 1, title = "Work", startMinuteOfDay = 540, endMinuteOfDay = 720)
        val b = ActivityEntity(id = 2, title = "Meeting", startMinuteOfDay = 660, endMinuteOfDay = 750)
        val conflicts = ScheduleEngine.detectOverlaps(listOf(a, b))
        assertEquals(1, conflicts.size)
        assertEquals(60, conflicts.first().overlapMinutes)
    }

    @Test
    fun `smart planner generates conflict-free schedule`() {
        val plan = ScheduleEngine.generateSmartPlan(
            PlannerParams(
                wakeMinute = 6 * 60,
                sleepMinute = 22 * 60 + 30,
                workEnabled = true,
                workStartMinute = 9 * 60,
                workEndMinute = 18 * 60,
                exerciseDurationMin = 45,
                learningDurationMin = 60,
                familyDurationMin = 90,
                personalGoalDurationMin = 60
            )
        )
        assertTrue(plan.activities.isNotEmpty())
        val monday = ScheduleEngine.activitiesForDay(plan.activities, 0)
        val conflicts = ScheduleEngine.detectOverlaps(monday)
        assertTrue("Smart plan should be conflict-free, got $conflicts", conflicts.isEmpty())
    }

    @Test
    fun `free slot finder returns available gap`() {
        val a = ActivityEntity(id = 1, title = "Morning", startMinuteOfDay = 360, endMinuteOfDay = 540)
        val b = ActivityEntity(id = 2, title = "Afternoon", startMinuteOfDay = 720, endMinuteOfDay = 1080)
        val slots = ScheduleEngine.findFreeSlots(listOf(a, b), windowStart = 360, windowEnd = 1080)
        assertEquals(1, slots.size)
        assertEquals(540, slots.first().startMinute)
        assertEquals(720, slots.first().endMinute)
    }

    @Test
    fun `csv export includes header and sample activities`() {
        val seed = SeedData.defaultActivities().mapIndexed { idx, a -> a.copy(id = idx + 1L) }
        val csv = BackupManager.toCsv(seed, use24Hour = false)
        assertTrue(csv.startsWith("Title,Category,Start Time"))
        assertTrue(csv.contains("Java and DSA learning"))
    }

    @Test
    fun `overnight duration and active window work accurately`() {
        val sleep = ActivityEntity(id = 1, title = "Sleep", startMinuteOfDay = 22 * 60 + 30, endMinuteOfDay = 6 * 60)
        assertTrue(sleep.isOvernight)
        assertEquals(450, sleep.durationMinutes)
        assertTrue(ScheduleEngine.isActivityActiveNow(sleep, 23 * 60))
        assertTrue(ScheduleEngine.isActivityActiveNow(sleep, 3 * 60))
        assertFalse(ScheduleEngine.isActivityActiveNow(sleep, 12 * 60))
    }

    @Test
    fun `next trigger millis returns future timestamp`() {
        val now = 1_700_000_000_000L
        val next = DateTimeUtils.nextTriggerMillis(
            dayMask = DateTimeUtils.ALL_DAYS_MASK,
            targetMinuteOfDay = 9 * 60,
            leadMinutesBefore = 5,
            nowMillis = now
        )
        assertNotNull(next)
        assertTrue(next!! > now)
    }
}
