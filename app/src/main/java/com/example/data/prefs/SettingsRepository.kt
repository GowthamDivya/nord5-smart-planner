package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "myday_prefs")

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val use24HourFormat: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val lockScreenDetailsVisible: Boolean = true,
    val defaultReminderMinutes: Int = 5,
    val snoozeDurationMinutes: Int = 10,
    val dailySummaryEnabled: Boolean = true,
    val dailySummaryHour: Int = 21,
    val dailySummaryMinute: Int = 30,
    val localOnlyPrivacyMode: Boolean = false,
    val oxygenBannerDismissed: Boolean = false,
    val hasSeededOnce: Boolean = false
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val LOCK_SCREEN_VISIBLE = booleanPreferencesKey("lock_screen_visible")
        val DEFAULT_REMINDER_MIN = intPreferencesKey("default_reminder_min")
        val SNOOZE_MIN = intPreferencesKey("snooze_min")
        val DAILY_SUMMARY_ENABLED = booleanPreferencesKey("daily_summary_enabled")
        val DAILY_SUMMARY_HOUR = intPreferencesKey("daily_summary_hour")
        val DAILY_SUMMARY_MINUTE = intPreferencesKey("daily_summary_minute")
        val LOCAL_ONLY_PRIVACY = booleanPreferencesKey("local_only_privacy")
        val OXYGEN_BANNER_DISMISSED = booleanPreferencesKey("oxygen_banner_dismissed")
        val HAS_SEEDED_ONCE = booleanPreferencesKey("has_seeded_once")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        UserSettings(
            themeMode = ThemeMode.entries.firstOrNull { it.name == themeStr } ?: ThemeMode.DARK,
            use24HourFormat = prefs[Keys.USE_24_HOUR] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            lockScreenDetailsVisible = prefs[Keys.LOCK_SCREEN_VISIBLE] ?: true,
            defaultReminderMinutes = prefs[Keys.DEFAULT_REMINDER_MIN] ?: 5,
            snoozeDurationMinutes = prefs[Keys.SNOOZE_MIN] ?: 10,
            dailySummaryEnabled = prefs[Keys.DAILY_SUMMARY_ENABLED] ?: true,
            dailySummaryHour = prefs[Keys.DAILY_SUMMARY_HOUR] ?: 21,
            dailySummaryMinute = prefs[Keys.DAILY_SUMMARY_MINUTE] ?: 30,
            localOnlyPrivacyMode = prefs[Keys.LOCAL_ONLY_PRIVACY] ?: false,
            oxygenBannerDismissed = prefs[Keys.OXYGEN_BANNER_DISMISSED] ?: false,
            hasSeededOnce = prefs[Keys.HAS_SEEDED_ONCE] ?: false
        )
    }

    suspend fun getSettingsOnce(): UserSettings = settingsFlow.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setUse24Hour(enabled: Boolean) {
        context.dataStore.edit { it[Keys.USE_24_HOUR] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun setLockScreenDetailsVisible(visible: Boolean) {
        context.dataStore.edit { it[Keys.LOCK_SCREEN_VISIBLE] = visible }
    }

    suspend fun setDefaultReminderMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_REMINDER_MIN] = minutes.coerceIn(0, 60) }
    }

    suspend fun setSnoozeDurationMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.SNOOZE_MIN] = minutes.coerceIn(5, 60) }
    }

    suspend fun setDailySummaryEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DAILY_SUMMARY_ENABLED] = enabled }
    }

    suspend fun setDailySummaryTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.DAILY_SUMMARY_HOUR] = hour.coerceIn(0, 23)
            it[Keys.DAILY_SUMMARY_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setLocalOnlyPrivacyMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LOCAL_ONLY_PRIVACY] = enabled }
    }

    suspend fun setOxygenBannerDismissed(dismissed: Boolean) {
        context.dataStore.edit { it[Keys.OXYGEN_BANNER_DISMISSED] = dismissed }
    }

    suspend fun markSeededOnce() {
        context.dataStore.edit { it[Keys.HAS_SEEDED_ONCE] = true }
    }
}
