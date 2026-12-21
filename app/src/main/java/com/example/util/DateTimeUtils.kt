package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.floor

/**
 * API 24+ compatible date and time helpers (avoids requiring core library desugaring).
 * Weekday convention used across MyDay: Monday = 0, Tuesday = 1, ..., Sunday = 6.
 */
object DateTimeUtils {

    const val ALL_DAYS_MASK: Int = 0b1111111 // 127
    const val WEEKDAYS_MASK: Int = 0b0011111 // Mon-Fri = 31
    const val WEEKEND_MASK: Int = 0b1100000  // Sat-Sun = 96

    val DAY_SHORT_LABELS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val DAY_INITIALS = listOf("M", "T", "W", "T", "F", "S", "S")
    val DAY_FULL_LABELS = listOf(
        "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
    )

    fun isDaySelected(mask: Int, dayIndex: Int): Boolean {
        if (dayIndex !in 0..6) return false
        return (mask and (1 shl dayIndex)) != 0
    }

    fun toggleDay(mask: Int, dayIndex: Int): Int {
        if (dayIndex !in 0..6) return mask
        return mask xor (1 shl dayIndex)
    }

    fun dayBit(dayIndex: Int): Int = 1 shl dayIndex.coerceIn(0, 6)

    fun formatDaysMask(mask: Int): String {
        return when (mask) {
            ALL_DAYS_MASK -> "Every day"
            WEEKDAYS_MASK -> "Weekdays"
            WEEKEND_MASK -> "Weekends"
            0 -> "No days"
            else -> DAY_SHORT_LABELS.filterIndexed { index, _ -> isDaySelected(mask, index) }
                .joinToString(", ")
        }
    }

    /** Returns local day index where Monday = 0 .. Sunday = 6. */
    fun currentDayIndex(nowMillis: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return calendarDayToIndex(cal.get(Calendar.DAY_OF_WEEK))
    }

    fun calendarDayToIndex(calendarDayOfWeek: Int): Int {
        return when (calendarDayOfWeek) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
    }

    /** Returns epoch day in the user's local timezone (safe for day-level keys). */
    fun todayEpochDay(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val offsetMillis = cal.timeZone.getOffset(nowMillis).toLong()
        return floor((nowMillis + offsetMillis) / 86_400_000.0).toLong()
    }

    fun epochDayToDayIndex(epochDay: Long): Int {
        // 1970-01-01 was Thursday (dayIndex = 3)
        val mod = ((epochDay + 3L) % 7L + 7L) % 7L
        return mod.toInt()
    }

    fun epochDayToCalendar(epochDay: Long): Calendar {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * 86_400_000L
        }
        return Calendar.getInstance().apply {
            set(
                utcCal.get(Calendar.YEAR),
                utcCal.get(Calendar.MONTH),
                utcCal.get(Calendar.DAY_OF_MONTH),
                0, 0, 0
            )
            set(Calendar.MILLISECOND, 0)
        }
    }

    fun currentMinuteOfDay(nowMillis: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun formatMinute(minuteOfDay: Int, use24Hour: Boolean): String {
        val normalized = ((minuteOfDay % 1440) + 1440) % 1440
        val hour24 = normalized / 60
        val min = normalized % 60
        return if (use24Hour) {
            String.format(Locale.US, "%02d:%02d", hour24, min)
        } else {
            val period = if (hour24 < 12) "AM" else "PM"
            val hour12 = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            String.format(Locale.US, "%d:%02d %s", hour12, min, period)
        }
    }

    fun formatTimeRange(startMin: Int, endMin: Int, use24Hour: Boolean): String {
        return "${formatMinute(startMin, use24Hour)} – ${formatMinute(endMin, use24Hour)}"
    }

    fun formatDuration(minutes: Int): String {
        val safe = minutes.coerceAtLeast(0)
        val hours = safe / 60
        val mins = safe % 60
        return when {
            hours > 0 && mins > 0 -> "${hours}h ${mins}m"
            hours > 0 -> "${hours}h"
            else -> "${mins}m"
        }
    }

    fun formatHoursDecimal(minutes: Int): String {
        val hours = minutes.coerceAtLeast(0) / 60.0
        return String.format(Locale.US, "%.1fh", hours)
    }

    fun formatDateHeader(nowMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("EEEE, MMM d", Locale.getDefault())
        return sdf.format(nowMillis)
    }

    fun formatShortDate(epochDay: Long): String {
        val cal = epochDayToCalendar(epochDay)
        val sdf = SimpleDateFormat("MMM d", Locale.getDefault())
        return sdf.format(cal.timeInMillis)
    }

    fun formatDayOfMonth(epochDay: Long): String {
        return epochDayToCalendar(epochDay).get(Calendar.DAY_OF_MONTH).toString()
    }

    fun formatClockParts(nowMillis: Long, use24Hour: Boolean): Triple<String, String, String> {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val min = cal.get(Calendar.MINUTE)
        val sec = cal.get(Calendar.SECOND)
        return if (use24Hour) {
            Triple(
                String.format(Locale.US, "%02d", hour24),
                String.format(Locale.US, "%02d", min),
                String.format(Locale.US, ":%02d", sec)
            )
        } else {
            val period = if (hour24 < 12) "AM" else "PM"
            val hour12 = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            Triple(
                String.format(Locale.US, "%02d", hour12),
                String.format(Locale.US, "%02d", min),
                String.format(Locale.US, ":%02d %s", sec, period)
            )
        }
    }

    fun greetingForHour(nowMillis: Long = System.currentTimeMillis()): String {
        val hour = Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 4..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Wind down"
        }
    }

    /** Computes duration handling overnight blocks (e.g., 22:30 -> 06:00 = 450 min). */
    fun durationMinutes(startMin: Int, endMin: Int): Int {
        return if (endMin > startMin) {
            endMin - startMin
        } else if (endMin < startMin) {
            (1440 - startMin) + endMin
        } else {
            30
        }
    }

    /** Returns the next trigger time in epoch millis for a given minuteOfDay and dayMask. */
    fun nextTriggerMillis(
        dayMask: Int,
        targetMinuteOfDay: Int,
        leadMinutesBefore: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        if (dayMask == 0) return null
        val triggerMin = ((targetMinuteOfDay - leadMinutesBefore) % 1440 + 1440) % 1440
        val hour = triggerMin / 60
        val minute = triggerMin % 60
        // If lead time wraps before midnight, trigger belongs to the preceding day.
        val dayShift = if (targetMinuteOfDay - leadMinutesBefore < 0) -1 else 0

        for (offset in 0..7) {
            val candidate = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, offset)
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (candidate.timeInMillis <= nowMillis + 5_000L) continue
            val activityDayCal = (candidate.clone() as Calendar).apply {
                if (dayShift != 0) add(Calendar.DAY_OF_YEAR, -dayShift)
            }
            val dayIndex = calendarDayToIndex(activityDayCal.get(Calendar.DAY_OF_WEEK))
            if (isDaySelected(dayMask, dayIndex)) {
                return candidate.timeInMillis
            }
        }
        return null
    }
}
