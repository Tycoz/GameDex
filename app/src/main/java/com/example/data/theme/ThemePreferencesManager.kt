package com.example.data.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

enum class AppThemeMode(val storageKey: String, val label: String) {
    LIGHT("light", "Clair"),
    DARK("dark", "Sombre"),
    SYSTEM("system", "Auto");

    companion object {
        fun fromStorageKey(key: String?): AppThemeMode {
            return entries.firstOrNull { it.storageKey == key } ?: SYSTEM
        }
    }
}

object ThemePreferencesManager {
    private const val PREFS_NAME = "gamedex_theme_prefs"
    private const val KEY_THEME_MODE = "app_theme_mode"

    private fun prefs(context: Context): SharedPreferences {
        return context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun getThemeMode(context: Context): AppThemeMode {
        val stored = prefs(context).getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.storageKey)
        return AppThemeMode.fromStorageKey(stored)
    }

    fun setThemeMode(context: Context, mode: AppThemeMode) {
        prefs(context).edit {
            putString(KEY_THEME_MODE, mode.storageKey)
        }
    }

    fun resolveIsDarkTheme(mode: AppThemeMode, isSystemInDarkTheme: Boolean): Boolean {
        return when (mode) {
            AppThemeMode.LIGHT -> false
            AppThemeMode.DARK -> true
            AppThemeMode.SYSTEM -> isSystemInDarkTheme
        }
    }

    fun nextQuickToggleMode(currentMode: AppThemeMode, isSystemInDarkTheme: Boolean): AppThemeMode {
        val currentlyDark = resolveIsDarkTheme(currentMode, isSystemInDarkTheme)
        return if (currentlyDark) AppThemeMode.LIGHT else AppThemeMode.DARK
    }
}
