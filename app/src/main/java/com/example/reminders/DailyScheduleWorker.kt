package com.example.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.MyDayDatabase
import com.example.data.prefs.SettingsRepository
import com.example.data.repository.MyDayRepository
import com.example.widget.MyDayWidgetProvider

class DailyScheduleWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return runCatching {
            NotificationChannels.ensureCreated(applicationContext)
            val repo = MyDayRepository(MyDayDatabase.getInstance(applicationContext).dao())
            val settings = SettingsRepository(applicationContext).getSettingsOnce()
            val activities = repo.getAllActivitiesOnce()
            ReminderScheduler.syncAllReminders(applicationContext, activities, settings)
            MyDayWidgetProvider.requestUpdate(applicationContext)
            Result.success()
        }.getOrElse { Result.retry() }
    }
}
