package com.example.data.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppThemeModeTest {

    @Test
    fun fromStorageKey_parsesKnownValuesAndDefaultsToSystem() {
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromStorageKey("light"))
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromStorageKey("dark"))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromStorageKey("system"))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromStorageKey("unknown"))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromStorageKey(null))
    }

    @Test
    fun resolveIsDarkTheme_matchesSelectedModeAndSystemSetting() {
        assertFalse(ThemePreferencesManager.resolveIsDarkTheme(AppThemeMode.LIGHT, isSystemInDarkTheme = true))
        assertFalse(ThemePreferencesManager.resolveIsDarkTheme(AppThemeMode.LIGHT, isSystemInDarkTheme = false))
        assertTrue(ThemePreferencesManager.resolveIsDarkTheme(AppThemeMode.DARK, isSystemInDarkTheme = true))
        assertTrue(ThemePreferencesManager.resolveIsDarkTheme(AppThemeMode.DARK, isSystemInDarkTheme = false))
        assertTrue(ThemePreferencesManager.resolveIsDarkTheme(AppThemeMode.SYSTEM, isSystemInDarkTheme = true))
        assertFalse(ThemePreferencesManager.resolveIsDarkTheme(AppThemeMode.SYSTEM, isSystemInDarkTheme = false))
    }

    @Test
    fun nextQuickToggleMode_togglesToOppositeAppearance() {
        assertEquals(
            AppThemeMode.LIGHT,
            ThemePreferencesManager.nextQuickToggleMode(AppThemeMode.DARK, isSystemInDarkTheme = false)
        )
        assertEquals(
            AppThemeMode.DARK,
            ThemePreferencesManager.nextQuickToggleMode(AppThemeMode.LIGHT, isSystemInDarkTheme = true)
        )
        assertEquals(
            AppThemeMode.LIGHT,
            ThemePreferencesManager.nextQuickToggleMode(AppThemeMode.SYSTEM, isSystemInDarkTheme = true)
        )
        assertEquals(
            AppThemeMode.DARK,
            ThemePreferencesManager.nextQuickToggleMode(AppThemeMode.SYSTEM, isSystemInDarkTheme = false)
        )
    }
}
