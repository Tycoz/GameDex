package com.example.util

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R

/**
 * Supported system App Shortcut actions for GameDex.
 */
enum class AppShortcutAction(val extraValue: String) {
    SCAN_GAME(AppShortcutsManager.ACTION_VALUE_SCAN_GAME),
    ADD_WISHLIST(AppShortcutsManager.ACTION_VALUE_ADD_WISHLIST)
}

/**
 * Registers dynamic Android App Shortcuts via [ShortcutManagerCompat] so intents always target
 * the real runtime applicationId (`com.aistudio.gamedex.vzqpw`) regardless of the source namespace (`com.example`).
 */
object AppShortcutsManager {

    private const val TAG = "AppShortcutsManager"

    const val EXTRA_SHORTCUT_ACTION = "com.example.EXTRA_SHORTCUT_ACTION"
    const val ACTION_VALUE_SCAN_GAME = "scan_game"
    const val ACTION_VALUE_ADD_WISHLIST = "add_wishlist"

    const val SHORTCUT_ID_SCAN_GAME = "shortcut_scan_game"
    const val SHORTCUT_ID_ADD_WISHLIST = "shortcut_add_wishlist"

    /**
     * Parses a raw extra string into an [AppShortcutAction], returning null for blank or unknown values.
     */
    fun parseActionValue(rawValue: String?): AppShortcutAction? {
        val normalized = rawValue?.trim()?.lowercase() ?: return null
        return when (normalized) {
            ACTION_VALUE_SCAN_GAME -> AppShortcutAction.SCAN_GAME
            ACTION_VALUE_ADD_WISHLIST -> AppShortcutAction.ADD_WISHLIST
            else -> null
        }
    }

    /**
     * Extracts an [AppShortcutAction] using a key-value extra provider (pure JVM-testable).
     */
    fun parseShortcutAction(extraProvider: (String) -> String?): AppShortcutAction? {
        return parseActionValue(extraProvider(EXTRA_SHORTCUT_ACTION))
    }

    /**
     * Extracts an [AppShortcutAction] from a launch or `onNewIntent` [Intent].
     */
    fun parseShortcutAction(intent: Intent?): AppShortcutAction? {
        if (intent == null) return null
        return parseShortcutAction { key ->
            runCatching { intent.getStringExtra(key) }.getOrNull()
        }
    }

    /**
     * Removes the shortcut extra from the [Intent] once read to avoid re-triggering on configuration changes.
     */
    fun clearShortcutExtra(intent: Intent?) {
        runCatching { intent?.removeExtra(EXTRA_SHORTCUT_ACTION) }
    }

    /**
     * Dynamically publishes GameDex's launcher shortcuts ("Scanner un jeu" and "Ajouter à la Wishlist").
     */
    fun registerDynamicShortcuts(context: Context) {
        runCatching {
            val appContext = context.applicationContext

            val scanIntent = Intent(appContext, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                putExtra(EXTRA_SHORTCUT_ACTION, ACTION_VALUE_SCAN_GAME)
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }

            val wishlistIntent = Intent(appContext, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                putExtra(EXTRA_SHORTCUT_ACTION, ACTION_VALUE_ADD_WISHLIST)
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }

            val scanShortcut = ShortcutInfoCompat.Builder(appContext, SHORTCUT_ID_SCAN_GAME)
                .setShortLabel("Scanner un jeu")
                .setLongLabel("Scanner un code-barres ou une jaquette")
                .setIcon(IconCompat.createWithResource(appContext, R.drawable.ic_shortcut_scan))
                .setIntent(scanIntent)
                .setRank(0)
                .build()

            val wishlistShortcut = ShortcutInfoCompat.Builder(appContext, SHORTCUT_ID_ADD_WISHLIST)
                .setShortLabel("Ajouter à la Wishlist")
                .setLongLabel("Ajouter un jeu à la Wishlist")
                .setIcon(IconCompat.createWithResource(appContext, R.drawable.ic_shortcut_wishlist))
                .setIntent(wishlistIntent)
                .setRank(1)
                .build()

            ShortcutManagerCompat.setDynamicShortcuts(
                appContext,
                listOf(scanShortcut, wishlistShortcut)
            )
        }.onFailure { err ->
            Log.w(TAG, "Unable to register dynamic App Shortcuts: ${err.message}")
        }
    }
}
