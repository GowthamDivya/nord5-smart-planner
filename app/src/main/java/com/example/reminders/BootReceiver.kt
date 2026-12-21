package com.example.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.MyDayDatabase
import com.example.data.prefs.SettingsRepository
import com.example.data.repository.MyDayRepository
import com.example.widget.MyDayWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                NotificationChannels.ensureCreated(appContext)
                val repo = MyDayRepository(MyDayDatabase.getInstance(appContext).dao())
                val settings = SettingsRepository(appContext).getSettingsOnce()
                ReminderScheduler.syncAllReminders(appContext, repo.getAllActivitiesOnce(), settings)
                ReminderScheduler.schedulePeriodicSyncWork(appContext)
                MyDayWidgetProvider.requestUpdate(appContext)
            } finally {
                pending.finish()
            }
        }
    }
}
