package com.example.data.theme

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ThemePreferencesManagerTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("gamedex_theme_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun defaultThemeMode_isSystem() {
        assertEquals(AppThemeMode.SYSTEM, ThemePreferencesManager.getThemeMode(context))
    }

    @Test
    fun setThemeMode_persistsLightDarkAndSystem() {
        ThemePreferencesManager.setThemeMode(context, AppThemeMode.LIGHT)
        assertEquals(AppThemeMode.LIGHT, ThemePreferencesManager.getThemeMode(context))

        ThemePreferencesManager.setThemeMode(context, AppThemeMode.DARK)
        assertEquals(AppThemeMode.DARK, ThemePreferencesManager.getThemeMode(context))

        ThemePreferencesManager.setThemeMode(context, AppThemeMode.SYSTEM)
        assertEquals(AppThemeMode.SYSTEM, ThemePreferencesManager.getThemeMode(context))
    }

    @Test
    fun resolveIsDarkTheme_respectsExplicitAndSystemModes() {
        assertFalse(ThemePreferencesManager.resolveIsDarkTheme(AppThemeMode.LIGHT, isSystemInDarkTheme = true))
        assertFalse(ThemePreferencesManager.resolveIsDarkTheme(AppThemeMode.LIGHT, isSystemInDarkTheme = false))

        assertTrue(ThemePreferencesManager.resolveIsDarkTheme(AppThemeMode.DARK, isSystemInDarkTheme = true))
        assertTrue(ThemePreferencesManager.resolveIsDarkTheme(AppThemeMode.DARK, isSystemInDarkTheme = false))

        assertTrue(ThemePreferencesManager.resolveIsDarkTheme(AppThemeMode.SYSTEM, isSystemInDarkTheme = true))
        assertFalse(ThemePreferencesManager.resolveIsDarkTheme(AppThemeMode.SYSTEM, isSystemInDarkTheme = false))
    }

    @Test
    fun nextQuickToggleMode_flipsBetweenDarkAndLight() {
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
