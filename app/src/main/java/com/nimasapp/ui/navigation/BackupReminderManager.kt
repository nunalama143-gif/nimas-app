package com.nimasapp.ui.navigation

import android.content.Context

enum class BackupReminderFrequency(val label: String, val days: Int) {
    Weekly("Weekly", 7),
    Biweekly("Every 2 Weeks", 14),
    Monthly("Monthly", 30)
}

object BackupReminderManager {
    private const val PREFS = "nimas_backup_reminder"
    private const val KEY_LAST_REMINDED = "last_reminded_epoch"
    private const val KEY_FREQUENCY_DAYS = "frequency_days"
    private const val KEY_INITIALIZED = "initialized"

    fun shouldShowReminder(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_INITIALIZED, false)) {
            prefs.edit()
                .putBoolean(KEY_INITIALIZED, true)
                .putLong(KEY_LAST_REMINDED, System.currentTimeMillis())
                .apply()
            return false
        }
        val lastMs = prefs.getLong(KEY_LAST_REMINDED, 0L)
        val freqDays = prefs.getInt(KEY_FREQUENCY_DAYS, BackupReminderFrequency.Weekly.days)
        val freqMs = freqDays * 24L * 60 * 60 * 1000
        return System.currentTimeMillis() - lastMs >= freqMs
    }

    fun markReminded(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putLong(KEY_LAST_REMINDED, System.currentTimeMillis()).apply()
    }

    fun getFrequency(context: Context): BackupReminderFrequency {
        val days = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_FREQUENCY_DAYS, BackupReminderFrequency.Weekly.days)
        return BackupReminderFrequency.entries.firstOrNull { it.days == days }
            ?: BackupReminderFrequency.Weekly
    }

    fun setFrequency(context: Context, frequency: BackupReminderFrequency) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt(KEY_FREQUENCY_DAYS, frequency.days).apply()
    }
}
