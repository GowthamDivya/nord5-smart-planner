package com.example.data.local

import com.example.data.model.ActivityCategory
import com.example.data.model.Priority
import com.example.util.DateTimeUtils

/**
 * Editable default personal timetable seeded on first launch.
 * Users can freely edit, reorder, duplicate, or delete every item.
 */
object SeedData {

    fun defaultActivities(): List<ActivityEntity> {
        val allDays = DateTimeUtils.ALL_DAYS_MASK
        val weekdays = DateTimeUtils.WEEKDAYS_MASK

        return listOf(
            ActivityEntity(
                title = "Wake up",
                notes = "Drink water, open curtains, avoid checking social media first.",
                category = ActivityCategory.ROUTINE.name,
                startMinuteOfDay = 6 * 60,        // 6:00 AM
                endMinuteOfDay = 6 * 60 + 15,     // 6:15 AM
                daysOfWeekMask = allDays,
                isRecurring = true,
                priority = Priority.HIGH.name,
                reminderEnabled = true,
                reminderMinutesBefore = 0,
                sortOrder = 0
            ),
            ActivityEntity(
                title = "Morning routine",
                notes = "Freshen up, stretch, quick mindfulness check-in.",
                category = ActivityCategory.ROUTINE.name,
                startMinuteOfDay = 6 * 60 + 15,   // 6:15 AM
                endMinuteOfDay = 6 * 60 + 45,     // 6:45 AM
                daysOfWeekMask = allDays,
                isRecurring = true,
                priority = Priority.MEDIUM.name,
                reminderEnabled = true,
                reminderMinutesBefore = 5,
                sortOrder = 1
            ),
            ActivityEntity(
                title = "Exercise",
                notes = "Strength training, cardio, or brisk outdoor run.",
                category = ActivityCategory.HEALTH.name,
                startMinuteOfDay = 6 * 60 + 45,   // 6:45 AM
                endMinuteOfDay = 7 * 60 + 30,     // 7:30 AM
                daysOfWeekMask = allDays,
                isRecurring = true,
                priority = Priority.HIGH.name,
                reminderEnabled = true,
                reminderMinutesBefore = 5,
                sortOrder = 2
            ),
            ActivityEntity(
                title = "Family and breakfast",
                notes = "Nutritious breakfast and unhurried morning catch-up.",
                category = ActivityCategory.FAMILY.name,
                startMinuteOfDay = 7 * 60 + 30,   // 7:30 AM
                endMinuteOfDay = 9 * 60,          // 9:00 AM
                daysOfWeekMask = allDays,
                isRecurring = true,
                priority = Priority.MEDIUM.name,
                reminderEnabled = true,
                reminderMinutesBefore = 5,
                sortOrder = 3
            ),
            ActivityEntity(
                title = "Work",
                notes = "Morning deep-focus sprint: tackle the highest-impact tasks first.",
                category = ActivityCategory.WORK.name,
                startMinuteOfDay = 9 * 60,        // 9:00 AM
                endMinuteOfDay = 13 * 60,         // 1:00 PM
                daysOfWeekMask = weekdays,
                isRecurring = true,
                priority = Priority.HIGH.name,
                reminderEnabled = true,
                reminderMinutesBefore = 5,
                sortOrder = 4
            ),
            ActivityEntity(
                title = "Lunch",
                notes = "Step away from screens, hydrate, and recharge.",
                category = ActivityCategory.FAMILY.name,
                startMinuteOfDay = 13 * 60,       // 1:00 PM
                endMinuteOfDay = 14 * 60,         // 2:00 PM
                daysOfWeekMask = allDays,
                isRecurring = true,
                priority = Priority.MEDIUM.name,
                reminderEnabled = true,
                reminderMinutesBefore = 5,
                sortOrder = 5
            ),
            ActivityEntity(
                title = "Work",
                notes = "Afternoon collaboration, code reviews, and wrapping up open loops.",
                category = ActivityCategory.WORK.name,
                startMinuteOfDay = 14 * 60,       // 2:00 PM
                endMinuteOfDay = 18 * 60 + 30,    // 6:30 PM
                daysOfWeekMask = weekdays,
                isRecurring = true,
                priority = Priority.HIGH.name,
                reminderEnabled = true,
                reminderMinutesBefore = 5,
                sortOrder = 6
            ),
            ActivityEntity(
                title = "Family time",
                notes = "Phone on silent — quality evening time and dinner together.",
                category = ActivityCategory.FAMILY.name,
                startMinuteOfDay = 18 * 60 + 30,  // 6:30 PM
                endMinuteOfDay = 20 * 60,         // 8:00 PM
                daysOfWeekMask = allDays,
                isRecurring = true,
                priority = Priority.HIGH.name,
                reminderEnabled = true,
                reminderMinutesBefore = 5,
                sortOrder = 7
            ),
            ActivityEntity(
                title = "Java and DSA learning",
                notes = "Practice 2–3 LeetCode problems, review time complexity & Java collections.",
                category = ActivityCategory.LEARNING.name,
                startMinuteOfDay = 20 * 60,       // 8:00 PM
                endMinuteOfDay = 21 * 60,         // 9:00 PM
                daysOfWeekMask = allDays,
                isRecurring = true,
                priority = Priority.HIGH.name,
                reminderEnabled = true,
                reminderMinutesBefore = 10,
                sortOrder = 8
            ),
            ActivityEntity(
                title = "Personal development",
                notes = "Reading, journaling, side projects, or planning tomorrow.",
                category = ActivityCategory.PERSONAL.name,
                startMinuteOfDay = 21 * 60,       // 9:00 PM
                endMinuteOfDay = 22 * 60,         // 10:00 PM
                daysOfWeekMask = allDays,
                isRecurring = true,
                priority = Priority.MEDIUM.name,
                reminderEnabled = true,
                reminderMinutesBefore = 5,
                sortOrder = 9
            ),
            ActivityEntity(
                title = "Prepare for sleep",
                notes = "Dim lights, enable Bedtime/Zen mode, charge phone away from pillow.",
                category = ActivityCategory.REST.name,
                startMinuteOfDay = 22 * 60,       // 10:00 PM
                endMinuteOfDay = 22 * 60 + 30,    // 10:30 PM
                daysOfWeekMask = allDays,
                isRecurring = true,
                priority = Priority.MEDIUM.name,
                reminderEnabled = true,
                reminderMinutesBefore = 5,
                sortOrder = 10
            ),
            ActivityEntity(
                title = "Sleep",
                notes = "Target 7.5 hours of uninterrupted restorative rest.",
                category = ActivityCategory.REST.name,
                startMinuteOfDay = 22 * 60 + 30,  // 10:30 PM
                endMinuteOfDay = 6 * 60,          // 6:00 AM (overnight)
                daysOfWeekMask = allDays,
                isRecurring = true,
                priority = Priority.HIGH.name,
                reminderEnabled = false,
                reminderMinutesBefore = 0,
                sortOrder = 11
            )
        )
    }
}
