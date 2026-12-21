package com.example

import android.app.Application
import com.example.data.local.MyDayDatabase
import com.example.data.prefs.SettingsRepository
import com.example.data.repository.MyDayRepository
import com.example.reminders.NotificationChannels
import com.example.reminders.ReminderScheduler

class MyDayApp : Application() {

    val database: MyDayDatabase by lazy { MyDayDatabase.getInstance(this) }
    val repository: MyDayRepository by lazy { MyDayRepository(database.dao()) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.ensureCreated(this)
        runCatching { ReminderScheduler.schedulePeriodicSyncWork(this) }
    }
}
