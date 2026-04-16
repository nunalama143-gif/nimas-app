package com.nimasapp.ui.navigation

import android.content.Context

object KioskManager {
    private const val PREFS = "nimas_kiosk_prefs"
    private const val KEY_ENABLED = "kiosk_enabled"

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_ENABLED, enabled).apply()
    }
}
