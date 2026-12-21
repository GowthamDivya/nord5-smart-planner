package com.example.reminders

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.MyDayDatabase
import com.example.data.model.CompletionStatus
import com.example.data.prefs.SettingsRepository
import com.example.data.repository.MyDayRepository
import com.example.domain.ScheduleEngine
import com.example.util.DateTimeUtils
import com.example.widget.MyDayWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        NotificationChannels.ensureCreated(context)
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = MyDayRepository(MyDayDatabase.getInstance(appContext).dao())
                val settings = SettingsRepository(appContext).getSettingsOnce()
                val notificationManager =
                    appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

                when (intent.action) {
                    ReminderScheduler.ACTION_SHOW_REMINDER -> {
                        val activityId = intent.getLongExtra(ReminderScheduler.EXTRA_ACTIVITY_ID, -1L)
                        val title = intent.getStringExtra(ReminderScheduler.EXTRA_ACTIVITY_TITLE) ?: "Scheduled Activity"
                        val startMin = intent.getIntExtra(ReminderScheduler.EXTRA_ACTIVITY_START_MIN, 0)
                        if (settings.notificationsEnabled) {
                            showActivityReminder(
                                context = appContext,
                                notificationManager = notificationManager,
                                activityId = activityId,
                                title = title,
                                startMinute = startMin,
                                use24Hour = settings.use24HourFormat,
                                soundEnabled = settings.soundEnabled,
                                vibrationEnabled = settings.vibrationEnabled,
                                lockScreenVisible = settings.lockScreenDetailsVisible && !settings.localOnlyPrivacyMode,
                                snoozeMin = settings.snoozeDurationMinutes
                            )
                        }
                        // Reschedule next occurrence automatically
                        ReminderScheduler.syncAllReminders(appContext, repo.getAllActivitiesOnce(), settings)
                    }

                    ReminderScheduler.ACTION_MARK_DONE -> {
                        val activityId = intent.getLongExtra(ReminderScheduler.EXTRA_ACTIVITY_ID, -1L)
                        val notifId = intent.getIntExtra(ReminderScheduler.EXTRA_NOTIFICATION_ID, -1)
                        if (notifId != -1) notificationManager.cancel(notifId)
                        if (activityId > 0L) {
                            repo.getActivityById(activityId)?.let { act ->
                                repo.setActivityStatus(act, DateTimeUtils.todayEpochDay(), CompletionStatus.COMPLETED)
                            }
                            MyDayWidgetProvider.requestUpdate(appContext)
                        }
                    }

                    ReminderScheduler.ACTION_SNOOZE -> {
                        val activityId = intent.getLongExtra(ReminderScheduler.EXTRA_ACTIVITY_ID, -1L)
                        val title = intent.getStringExtra(ReminderScheduler.EXTRA_ACTIVITY_TITLE) ?: "Scheduled Activity"
                        val startMin = intent.getIntExtra(ReminderScheduler.EXTRA_ACTIVITY_START_MIN, 0)
                        val snoozeMin = intent.getIntExtra(
                            ReminderScheduler.EXTRA_SNOOZE_MINUTES,
                            settings.snoozeDurationMinutes
                        )
                        val notifId = intent.getIntExtra(ReminderScheduler.EXTRA_NOTIFICATION_ID, -1)
                        if (notifId != -1) notificationManager.cancel(notifId)
                        ReminderScheduler.scheduleSnooze(appContext, activityId, title, startMin, snoozeMin)
                    }

                    ReminderScheduler.ACTION_DAILY_SUMMARY -> {
                        if (settings.notificationsEnabled && settings.dailySummaryEnabled) {
                            val activities = repo.getAllActivitiesOnce()
                            val logs = repo.getAllLogsOnce()
                            val analytics = ScheduleEngine.computeAnalytics(activities, logs)
                            val totalToday = analytics.completedToday + analytics.missedToday + analytics.pendingToday
                            val summary = ScheduleEngine.buildDailySummary(
                                completed = analytics.completedToday,
                                missed = analytics.missedToday,
                                total = totalToday,
                                streak = analytics.overallStreak,
                                focusMinutesCompleted = 0
                            )
                            showDailySummary(
                                context = appContext,
                                notificationManager = notificationManager,
                                title = summary.headline,
                                message = summary.message,
                                lockScreenVisible = settings.lockScreenDetailsVisible && !settings.localOnlyPrivacyMode
                            )
                        }
                        ReminderScheduler.syncAllReminders(appContext, repo.getAllActivitiesOnce(), settings)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun showTestReminder(context: Context, use24Hour: Boolean, soundEnabled: Boolean, vibrationEnabled: Boolean) {
            NotificationChannels.ensureCreated(context)
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            showActivityReminder(
                context = context,
                notificationManager = nm,
                activityId = 999L,
                title = "Java and DSA learning",
                startMinute = DateTimeUtils.currentMinuteOfDay(),
                use24Hour = use24Hour,
                soundEnabled = soundEnabled,
                vibrationEnabled = vibrationEnabled,
                lockScreenVisible = true,
                snoozeMin = 10
            )
        }

        private fun showActivityReminder(
            context: Context,
            notificationManager: NotificationManager,
            activityId: Long,
            title: String,
            startMinute: Int,
            use24Hour: Boolean,
            soundEnabled: Boolean,
            vibrationEnabled: Boolean,
            lockScreenVisible: Boolean,
            snoozeMin: Int
        ) {
            val notifId = (activityId.hashCode() and 0x7FFF) + 100
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPi = PendingIntent.getActivity(
                context,
                notifId,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val doneIntent = Intent(context, ReminderReceiver::class.java).apply {
                action = ReminderScheduler.ACTION_MARK_DONE
                putExtra(ReminderScheduler.EXTRA_ACTIVITY_ID, activityId)
                putExtra(ReminderScheduler.EXTRA_NOTIFICATION_ID, notifId)
            }
            val donePi = PendingIntent.getBroadcast(
                context,
                notifId + 1000,
                doneIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val snoozeIntent = Intent(context, ReminderReceiver::class.java).apply {
                action = ReminderScheduler.ACTION_SNOOZE
                putExtra(ReminderScheduler.EXTRA_ACTIVITY_ID, activityId)
                putExtra(ReminderScheduler.EXTRA_ACTIVITY_TITLE, title)
                putExtra(ReminderScheduler.EXTRA_ACTIVITY_START_MIN, startMinute)
                putExtra(ReminderScheduler.EXTRA_SNOOZE_MINUTES, snoozeMin)
                putExtra(ReminderScheduler.EXTRA_NOTIFICATION_ID, notifId)
            }
            val snoozePi = PendingIntent.getBroadcast(
                context,
                notifId + 2000,
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val formattedTime = DateTimeUtils.formatMinute(startMinute, use24Hour)
            val visibility = if (lockScreenVisible) {
                NotificationCompat.VISIBILITY_PUBLIC
            } else {
                NotificationCompat.VISIBILITY_PRIVATE
            }

            val defaults = (if (soundEnabled) NotificationCompat.DEFAULT_SOUND else 0) or
                (if (vibrationEnabled) NotificationCompat.DEFAULT_VIBRATE else 0)

            val builder = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_REMINDERS)
                .setSmallIcon(R.drawable.ic_stat_myday)
                .setContentTitle(title)
                .setContentText("Scheduled for $formattedTime • Tap Done or Snooze")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(visibility)
                .setAutoCancel(true)
                .setContentIntent(openPi)
                .setDefaults(defaults)
                .addAction(0, "Done", donePi)
                .addAction(0, "Snooze ${snoozeMin}m", snoozePi)

            runCatching { notificationManager.notify(notifId, builder.build()) }
        }

        private fun showDailySummary(
            context: Context,
            notificationManager: NotificationManager,
            title: String,
            message: String,
            lockScreenVisible: Boolean
        ) {
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPi = PendingIntent.getActivity(
                context,
                5555,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val builder = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_SUMMARY)
                .setSmallIcon(R.drawable.ic_stat_myday)
                .setContentTitle("MyDay: $title")
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setVisibility(
                    if (lockScreenVisible) NotificationCompat.VISIBILITY_PUBLIC
                    else NotificationCompat.VISIBILITY_PRIVATE
                )
                .setAutoCancel(true)
                .setContentIntent(openPi)

            runCatching { notificationManager.notify(5555, builder.build()) }
        }
    }
}
