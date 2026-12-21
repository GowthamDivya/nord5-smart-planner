package com.example.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.local.ActivityEntity
import com.example.data.prefs.UserSettings
import com.example.util.DateTimeUtils
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    const val ACTION_SHOW_REMINDER = "com.example.ACTION_SHOW_REMINDER"
    const val ACTION_MARK_DONE = "com.example.ACTION_MARK_DONE"
    const val ACTION_SNOOZE = "com.example.ACTION_SNOOZE"
    const val ACTION_DAILY_SUMMARY = "com.example.ACTION_DAILY_SUMMARY"

    const val EXTRA_ACTIVITY_ID = "extra_activity_id"
    const val EXTRA_ACTIVITY_TITLE = "extra_activity_title"
    const val EXTRA_ACTIVITY_START_MIN = "extra_activity_start_min"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"

    private const val DAILY_SUMMARY_REQUEST_CODE = 99_001
    private const val PERIODIC_SYNC_WORK = "myday_periodic_reminder_sync"

    fun syncAllReminders(
        context: Context,
        activities: List<ActivityEntity>,
        settings: UserSettings
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        // Cancel existing activity alarms up to our tracked IDs first
        activities.forEach { cancelActivityReminder(context, it.id) }

        if (!settings.notificationsEnabled) {
            cancelDailySummary(context)
            return
        }

        val now = System.currentTimeMillis()
        activities.filter { it.reminderEnabled && it.daysOfWeekMask != 0 }.forEach { activity ->
            val triggerAt = DateTimeUtils.nextTriggerMillis(
                dayMask = activity.daysOfWeekMask,
                targetMinuteOfDay = activity.startMinuteOfDay,
                leadMinutesBefore = activity.reminderMinutesBefore,
                nowMillis = now
            ) ?: return@forEach

            scheduleExactOrFallback(
                context = context,
                alarmManager = alarmManager,
                requestCode = activityRequestCode(activity.id),
                triggerAtMillis = triggerAt,
                intent = Intent(context, ReminderReceiver::class.java).apply {
                    action = ACTION_SHOW_REMINDER
                    putExtra(EXTRA_ACTIVITY_ID, activity.id)
                    putExtra(EXTRA_ACTIVITY_TITLE, activity.title)
                    putExtra(EXTRA_ACTIVITY_START_MIN, activity.startMinuteOfDay)
                }
            )
        }

        if (settings.dailySummaryEnabled) {
            val summaryMin = settings.dailySummaryHour * 60 + settings.dailySummaryMinute
            val summaryTrigger = DateTimeUtils.nextTriggerMillis(
                dayMask = DateTimeUtils.ALL_DAYS_MASK,
                targetMinuteOfDay = summaryMin,
                leadMinutesBefore = 0,
                nowMillis = now
            )
            if (summaryTrigger != null) {
                scheduleExactOrFallback(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = DAILY_SUMMARY_REQUEST_CODE,
                    triggerAtMillis = summaryTrigger,
                    intent = Intent(context, ReminderReceiver::class.java).apply {
                        action = ACTION_DAILY_SUMMARY
                    }
                )
            }
        } else {
            cancelDailySummary(context)
        }
    }

    fun scheduleSnooze(
        context: Context,
        activityId: Long,
        title: String,
        startMinute: Int,
        snoozeMinutes: Int
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = System.currentTimeMillis() + snoozeMinutes.coerceAtLeast(1) * 60_000L
        val requestCode = (activityRequestCode(activityId) + 50_000)
        scheduleExactOrFallback(
            context = context,
            alarmManager = alarmManager,
            requestCode = requestCode,
            triggerAtMillis = triggerAt,
            intent = Intent(context, ReminderReceiver::class.java).apply {
                action = ACTION_SHOW_REMINDER
                putExtra(EXTRA_ACTIVITY_ID, activityId)
                putExtra(EXTRA_ACTIVITY_TITLE, title)
                putExtra(EXTRA_ACTIVITY_START_MIN, startMinute)
            }
        )
    }

    fun cancelActivityReminder(context: Context, activityId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_SHOW_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            activityRequestCode(activityId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    private fun cancelDailySummary(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_DAILY_SUMMARY
        }
        val pi = PendingIntent.getBroadcast(
            context,
            DAILY_SUMMARY_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    fun schedulePeriodicSyncWork(context: Context) {
        val request = PeriodicWorkRequestBuilder<DailyScheduleWorker>(12, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_SYNC_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    private fun scheduleExactOrFallback(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        triggerAtMillis: Long,
        intent: Intent
    ) {
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canUseExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        runCatching {
            if (canUseExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        }.onFailure {
            runCatching {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        }
    }

    private fun activityRequestCode(activityId: Long): Int = (10_000 + (activityId % 30_000)).toInt()
}
