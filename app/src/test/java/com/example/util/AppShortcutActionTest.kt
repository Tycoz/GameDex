package com.example.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppShortcutActionTest {

    @Test
    fun parseActionValue_recognizesScanGameAndAddWishlist() {
        assertEquals(
            AppShortcutAction.SCAN_GAME,
            AppShortcutsManager.parseActionValue("scan_game")
        )
        assertEquals(
            AppShortcutAction.SCAN_GAME,
            AppShortcutsManager.parseActionValue("  SCAN_GAME  ")
        )
        assertEquals(
            AppShortcutAction.ADD_WISHLIST,
            AppShortcutsManager.parseActionValue("add_wishlist")
        )
        assertEquals(
            AppShortcutAction.ADD_WISHLIST,
            AppShortcutsManager.parseActionValue(" Add_Wishlist ")
        )
    }

    @Test
    fun parseActionValue_returnsNullForEmptyOrUnknownValues() {
        assertNull(AppShortcutsManager.parseActionValue(null))
        assertNull(AppShortcutsManager.parseActionValue(""))
        assertNull(AppShortcutsManager.parseActionValue("   "))
        assertNull(AppShortcutsManager.parseActionValue("open_settings"))
        assertNull(AppShortcutsManager.parseActionValue("scan"))
    }

    @Test
    fun parseShortcutAction_extractsExpectedExtraKeyFromIntentExtras() {
        val scanExtras = mapOf(AppShortcutsManager.EXTRA_SHORTCUT_ACTION to "scan_game")
        val wishlistExtras = mapOf(AppShortcutsManager.EXTRA_SHORTCUT_ACTION to "add_wishlist")
        val unrelatedExtras = mapOf("other_key" to "scan_game")
        val unknownExtras = mapOf(AppShortcutsManager.EXTRA_SHORTCUT_ACTION to "unknown_action")

        assertEquals(
            AppShortcutAction.SCAN_GAME,
            AppShortcutsManager.parseShortcutAction { key -> scanExtras[key] }
        )
        assertEquals(
            AppShortcutAction.ADD_WISHLIST,
            AppShortcutsManager.parseShortcutAction { key -> wishlistExtras[key] }
        )
        assertNull(AppShortcutsManager.parseShortcutAction { key -> unrelatedExtras[key] })
        assertNull(AppShortcutsManager.parseShortcutAction { key -> unknownExtras[key] })
        assertNull(AppShortcutsManager.parseShortcutAction(null))
    }
}
