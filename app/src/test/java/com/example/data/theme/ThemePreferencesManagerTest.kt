package com.example.data.theme

import android.content.Context
import android.os.Build
import androidx.compose.material3.darkColorScheme
import androidx.test.core.app.ApplicationProvider
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.AmoledSurface
import com.example.ui.theme.withAmoledBlack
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
    fun defaultAmoledAndDynamicColors_areDisabled() {
        assertFalse(ThemePreferencesManager.getUseAmoledBlack(context))
        assertFalse(ThemePreferencesManager.getUseDynamicColors(context))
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
    fun setUseAmoledBlack_persistsBooleanPreference() {
        ThemePreferencesManager.setUseAmoledBlack(context, true)
        assertTrue(ThemePreferencesManager.getUseAmoledBlack(context))

        ThemePreferencesManager.setUseAmoledBlack(context, false)
        assertFalse(ThemePreferencesManager.getUseAmoledBlack(context))
    }

    @Test
    fun setUseDynamicColors_persistsBooleanPreference() {
        ThemePreferencesManager.setUseDynamicColors(context, true)
        assertTrue(ThemePreferencesManager.getUseDynamicColors(context))

        ThemePreferencesManager.setUseDynamicColors(context, false)
        assertFalse(ThemePreferencesManager.getUseDynamicColors(context))
    }

    @Test
    fun resolveAmoledAndDynamicColors_respectsDarkThemeAndAndroid12ApiGate() {
        // AMOLED only applies when dark theme is active
        assertTrue(ThemePreferencesManager.resolveUseAmoledBlack(isDarkTheme = true, useAmoledBlack = true))
        assertFalse(ThemePreferencesManager.resolveUseAmoledBlack(isDarkTheme = false, useAmoledBlack = true))
        assertFalse(ThemePreferencesManager.resolveUseAmoledBlack(isDarkTheme = true, useAmoledBlack = false))

        // Dynamic colors require Android 12+ (API 31 / S)
        assertFalse(ThemePreferencesManager.isDynamicColorSupported(sdkInt = Build.VERSION_CODES.R))
        assertTrue(ThemePreferencesManager.isDynamicColorSupported(sdkInt = Build.VERSION_CODES.S))
        assertFalse(ThemePreferencesManager.resolveUseDynamicColors(useDynamicColors = true, sdkInt = Build.VERSION_CODES.R))
        assertTrue(ThemePreferencesManager.resolveUseDynamicColors(useDynamicColors = true, sdkInt = Build.VERSION_CODES.S))
        assertFalse(ThemePreferencesManager.resolveUseDynamicColors(useDynamicColors = false, sdkInt = Build.VERSION_CODES.S))
    }

    @Test
    fun withAmoledBlack_overridesBackgroundAndCardSurfaceToPureOledColors() {
        val amoledScheme = darkColorScheme().withAmoledBlack()
        assertEquals(AmoledBlack, amoledScheme.background)
        assertEquals(AmoledSurface, amoledScheme.surface)
        assertEquals(AmoledBlack, amoledScheme.surfaceContainerLowest)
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
