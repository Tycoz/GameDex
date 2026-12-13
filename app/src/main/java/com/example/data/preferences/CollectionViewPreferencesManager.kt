package com.example.data.preferences

import android.content.Context
import android.content.SharedPreferences

/**
 * Display layout mode for the Collection screen.
 */
enum class CollectionViewMode(val storageKey: String) {
    LIST("list"),
    GRID("grid");

    fun toggled(): CollectionViewMode = if (this == LIST) GRID else LIST

    companion object {
        fun fromStorageKey(key: String?): CollectionViewMode =
            entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: LIST
    }
}

/**
 * Persists the user's preferred Collection view layout (List vs Grid) across app restarts.
 */
class CollectionViewPreferencesManager(private val prefs: SharedPreferences) {

    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    )

    fun getViewMode(): CollectionViewMode {
        return CollectionViewMode.fromStorageKey(prefs.getString(KEY_VIEW_MODE, null))
    }

    fun setViewMode(mode: CollectionViewMode) {
        prefs.edit().putString(KEY_VIEW_MODE, mode.storageKey).apply()
    }

    companion object {
        private const val PREFS_NAME = "gamedex_collection_view_prefs"
        private const val KEY_VIEW_MODE = "collection_view_mode"
    }
}
