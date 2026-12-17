package com.id8devhub.fieldora.ui

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

object ThemeSettings {
    private const val PREFS = "fieldora_settings"
    private const val KEY_THEME = "theme_mode"
    const val SYSTEM = "System"
    const val LIGHT = "Light"
    const val DARK = "Dark"

    fun current(context: Context): String = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_THEME, SYSTEM) ?: SYSTEM
    fun apply(context: Context) {
        AppCompatDelegate.setDefaultNightMode(when (current(context)) {
            LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            DARK -> AppCompatDelegate.MODE_NIGHT_YES
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        })
    }
    fun set(context: Context, value: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_THEME, value).apply()
        apply(context)
    }
}
