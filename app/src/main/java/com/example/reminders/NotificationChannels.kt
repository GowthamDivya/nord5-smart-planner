package com.example.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.example.R

object NotificationChannels {
    const val CHANNEL_REMINDERS = "myday_reminders"
    const val CHANNEL_UPCOMING = "myday_upcoming"
    const val CHANNEL_SUMMARY = "myday_summary"

    fun ensureCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val reminders = NotificationChannel(
            CHANNEL_REMINDERS,
            context.getString(R.string.channel_reminders_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_reminders_desc)
            enableVibration(true)
            enableLights(true)
            setShowBadge(true)
        }

        val upcoming = NotificationChannel(
            CHANNEL_UPCOMING,
            context.getString(R.string.channel_upcoming_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_upcoming_desc)
            enableVibration(false)
            setShowBadge(true)
        }

        val summary = NotificationChannel(
            CHANNEL_SUMMARY,
            context.getString(R.string.channel_summary_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_summary_desc)
            enableVibration(false)
            setShowBadge(false)
        }

        manager.createNotificationChannels(listOf(reminders, upcoming, summary))
    }
}
