package com.example.widget

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import com.example.data.model.GameItem
import com.example.data.model.PlayStatus
import com.example.util.CurrencyFormatUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lightweight persisted summary rendered by the GameDex home screen widget.
 */
data class WidgetSnapshot(
    val totalGamesCount: Int = 0,
    val totalEstimatedValue: Double = 0.0,
    val currentPlayingTitle: String = "",
    val currentPlayingPlatform: String = "",
    val updatedAt: Long = 0L
)

/**
 * Pure JVM-testable helper responsible for extracting and formatting widget display data
 * from the collection list.
 */
object WidgetSnapshotFormatter {

    const val EMPTY_PLAYING_LABEL = "Aucun jeu en cours"

    /**
     * Builds a [WidgetSnapshot] from the full list of games.
     * - Only active owned collection games (`!isWishlist && !isSold`) count toward totals and "En cours".
     * - Picks the first active owned game whose resolved play status is [PlayStatus.PLAYING].
     */
    fun fromGames(
        games: List<GameItem>,
        nowMillis: Long = System.currentTimeMillis()
    ): WidgetSnapshot {
        val ownedGames = games.filter { it.isActiveCollectionGame }
        val totalEstimatedValue = ownedGames.sumOf { game ->
            val value = game.estimatedValue
            if (value.isFinite() && value > 0.0) value else 0.0
        }
        val playingGame = ownedGames.firstOrNull { it.resolvedPlayStatus == PlayStatus.PLAYING }

        return WidgetSnapshot(
            totalGamesCount = ownedGames.size,
            totalEstimatedValue = totalEstimatedValue,
            currentPlayingTitle = playingGame?.title?.trim().orEmpty(),
            currentPlayingPlatform = playingGame?.platform?.trim().orEmpty(),
            updatedAt = nowMillis
        )
    }

    fun hasCurrentPlayingGame(snapshot: WidgetSnapshot): Boolean {
        return snapshot.currentPlayingTitle.isNotBlank()
    }

    fun formatGamesCountLabel(count: Int): String {
        val safeCount = count.coerceAtLeast(0)
        return if (safeCount <= 1) "$safeCount jeu possédé" else "$safeCount jeux possédés"
    }

    fun formatCompactGamesCountLabel(count: Int): String {
        val safeCount = count.coerceAtLeast(0)
        return if (safeCount <= 1) "$safeCount jeu" else "$safeCount jeux"
    }

    fun formatEstimatedValue(value: Double): String {
        val safeValue = if (value.isFinite() && value > 0.0) value else 0.0
        return CurrencyFormatUtil.formatEuro(safeValue)
    }

    fun formatCurrentPlayingLine(snapshot: WidgetSnapshot): String {
        val title = snapshot.currentPlayingTitle.trim()
        if (title.isEmpty()) return EMPTY_PLAYING_LABEL
        val platform = snapshot.currentPlayingPlatform.trim()
        return if (platform.isNotEmpty()) "$title • $platform" else title
    }

    fun hasSameDisplayData(first: WidgetSnapshot, second: WidgetSnapshot): Boolean {
        return first.totalGamesCount == second.totalGamesCount &&
            first.totalEstimatedValue.toRawBits() == second.totalEstimatedValue.toRawBits() &&
            first.currentPlayingTitle == second.currentPlayingTitle &&
            first.currentPlayingPlatform == second.currentPlayingPlatform
    }
}

/**
 * SharedPreferences-backed lightweight cache for the GameDex Glance AppWidget.
 */
object WidgetSnapshotPreferences {

    private const val TAG = "WidgetSnapshotPrefs"
    private const val PREFS_NAME = "gamedex_widget_snapshot"

    private const val KEY_TOTAL_GAMES_COUNT = "total_games_count"
    private const val KEY_TOTAL_ESTIMATED_VALUE_BITS = "total_estimated_value_bits"
    private const val KEY_CURRENT_PLAYING_TITLE = "current_playing_title"
    private const val KEY_CURRENT_PLAYING_PLATFORM = "current_playing_platform"
    private const val KEY_UPDATED_AT = "updated_at"

    internal val GLANCE_REVISION_KEY = intPreferencesKey("widget_snapshot_revision")

    fun saveSnapshot(context: Context, snapshot: WidgetSnapshot) {
        val safeValue = if (snapshot.totalEstimatedValue.isFinite() && snapshot.totalEstimatedValue > 0.0) {
            snapshot.totalEstimatedValue
        } else {
            0.0
        }
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_TOTAL_GAMES_COUNT, snapshot.totalGamesCount.coerceAtLeast(0))
            .putLong(KEY_TOTAL_ESTIMATED_VALUE_BITS, safeValue.toRawBits())
            .putString(KEY_CURRENT_PLAYING_TITLE, snapshot.currentPlayingTitle.trim())
            .putString(KEY_CURRENT_PLAYING_PLATFORM, snapshot.currentPlayingPlatform.trim())
            .putLong(KEY_UPDATED_AT, snapshot.updatedAt)
            .apply()
    }

    fun loadSnapshot(context: Context): WidgetSnapshot {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val count = prefs.getInt(KEY_TOTAL_GAMES_COUNT, 0).coerceAtLeast(0)
        val rawBits = prefs.getLong(KEY_TOTAL_ESTIMATED_VALUE_BITS, 0.0.toRawBits())
        val decodedValue = Double.fromBits(rawBits).let { if (it.isFinite() && it > 0.0) it else 0.0 }
        val playingTitle = prefs.getString(KEY_CURRENT_PLAYING_TITLE, "").orEmpty()
        val playingPlatform = prefs.getString(KEY_CURRENT_PLAYING_PLATFORM, "").orEmpty()
        val updatedAt = prefs.getLong(KEY_UPDATED_AT, 0L)

        return WidgetSnapshot(
            totalGamesCount = count,
            totalEstimatedValue = decodedValue,
            currentPlayingTitle = playingTitle,
            currentPlayingPlatform = playingPlatform,
            updatedAt = updatedAt
        )
    }

    fun clearSnapshot(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
    }

    /**
     * Recomputes the widget snapshot from [games], persists it to SharedPreferences when changed,
     * and safely refreshes all placed [GameDexWidget] instances on [Dispatchers.IO].
     */
    suspend fun updateFromGamesAndRefreshWidget(
        context: Context,
        games: List<GameItem>
    ) = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val newSnapshot = WidgetSnapshotFormatter.fromGames(games)
        val previous = loadSnapshot(appContext)
        if (previous.updatedAt > 0L && WidgetSnapshotFormatter.hasSameDisplayData(previous, newSnapshot)) {
            return@withContext
        }

        saveSnapshot(appContext, newSnapshot)
        refreshAllWidgetsSafely(appContext)
    }

    /**
     * Safely triggers recomposition for all placed [GameDexWidget] instances.
     */
    suspend fun refreshAllWidgetsSafely(context: Context) = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        try {
            val manager = GlanceAppWidgetManager(appContext)
            val glanceIds = manager.getGlanceIds(GameDexWidget::class.java)
            for (glanceId in glanceIds) {
                runCatching {
                    updateAppWidgetState(appContext, glanceId) { prefs ->
                        val nextRev = (prefs[GLANCE_REVISION_KEY] ?: 0) + 1
                        prefs[GLANCE_REVISION_KEY] = nextRev
                    }
                }
            }
            GameDexWidget().updateAll(appContext)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to refresh GameDex home widget: ${e.message}")
        }
    }
}
