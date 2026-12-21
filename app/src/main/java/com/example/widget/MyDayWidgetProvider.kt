package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.MyDayDatabase
import com.example.data.model.CompletionStatus
import com.example.data.prefs.SettingsRepository
import com.example.data.repository.MyDayRepository
import com.example.domain.ScheduleEngine
import com.example.util.DateTimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MyDayWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateAllWidgets(context.applicationContext, appWidgetManager, appWidgetIds)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_REFRESH) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val mgr = AppWidgetManager.getInstance(context)
                    val ids = mgr.getAppWidgetIds(ComponentName(context, MyDayWidgetProvider::class.java))
                    updateAllWidgets(context.applicationContext, mgr, ids)
                } finally {
                    pending.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_REFRESH = "com.example.ACTION_WIDGET_REFRESH"

        fun requestUpdate(context: Context) {
            val intent = Intent(context, MyDayWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_REFRESH
            }
            context.sendBroadcast(intent)
        }

        private suspend fun updateAllWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            if (appWidgetIds.isEmpty()) return
            val repo = MyDayRepository(MyDayDatabase.getInstance(context).dao())
            val settings = SettingsRepository(context).getSettingsOnce()
            val activities = repo.getAllActivitiesOnce()
            val todayEpoch = DateTimeUtils.todayEpochDay()
            val todayLogs = repo.getLogsForDayOnce(todayEpoch)
            val todayIdx = DateTimeUtils.epochDayToDayIndex(todayEpoch)
            val currentMin = DateTimeUtils.currentMinuteOfDay()

            val todayItems = ScheduleEngine.activitiesForDay(activities, todayIdx)
            val trackable = todayItems.filterNot { it.isOvernight && it.title == "Sleep" }
            val completedCount = trackable.count { act ->
                todayLogs.firstOrNull { it.activityId == act.id }?.status == CompletionStatus.COMPLETED.name
            }
            val pct = if (trackable.isEmpty()) 0 else (completedCount * 100) / trackable.size

            val currentAct = todayItems.firstOrNull { ScheduleEngine.isActivityActiveNow(it, currentMin) }
            val nextAct = todayItems.firstOrNull { it.startMinuteOfDay > currentMin }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPi = PendingIntent.getActivity(
                context,
                7777,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            appWidgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_myday)
                views.setTextViewText(R.id.widget_date, DateTimeUtils.formatDateHeader())
                views.setTextViewText(R.id.widget_progress, "$pct% • $completedCount/${trackable.size}")

                if (currentAct != null) {
                    views.setTextViewText(R.id.widget_current_label, "NOW")
                    views.setTextViewText(R.id.widget_current_title, currentAct.title)
                    views.setTextViewText(
                        R.id.widget_current_time,
                        DateTimeUtils.formatTimeRange(
                            currentAct.startMinuteOfDay,
                            currentAct.endMinuteOfDay,
                            settings.use24HourFormat
                        )
                    )
                } else {
                    views.setTextViewText(R.id.widget_current_label, "STATUS")
                    views.setTextViewText(
                        R.id.widget_current_title,
                        context.getString(R.string.widget_all_done)
                    )
                    views.setTextViewText(R.id.widget_current_time, "Open MyDay to plan more")
                }

                if (nextAct != null) {
                    val timeStr = DateTimeUtils.formatMinute(nextAct.startMinuteOfDay, settings.use24HourFormat)
                    views.setTextViewText(R.id.widget_next, "Next: $timeStr — ${nextAct.title}")
                } else {
                    views.setTextViewText(R.id.widget_next, context.getString(R.string.widget_no_upcoming))
                }

                views.setOnClickPendingIntent(R.id.widget_root, openPi)
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
