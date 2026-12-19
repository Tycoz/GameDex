package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

/**
 * Monthly valuation snapshot of a user's owned game collection (strictly excluding Wishlist items).
 * Stored in Firestore under `users/{uid}/valuation_snapshots/{monthKey}` where `monthKey` is "YYYY-MM".
 */
@Keep
@IgnoreExtraProperties
data class CollectionValuationSnapshot(
    val monthKey: String = "",
    val timestamp: Long = 0L,
    val gameCount: Int = 0,
    val totalInvested: Double = 0.0,
    val totalEstimatedValue: Double = 0.0
) {
    fun toFirestoreMap(): Map<String, Any> {
        val safeInvested = sanitizeNonNegativeAmount(totalInvested)
        val safeEstimated = sanitizeNonNegativeAmount(totalEstimatedValue)
        return mapOf(
            "monthKey" to monthKey.trim(),
            "timestamp" to timestamp.coerceAtLeast(1L),
            "gameCount" to gameCount.coerceAtLeast(0),
            "totalInvested" to safeInvested,
            "totalEstimatedValue" to safeEstimated
        )
    }

    /**
     * Returns true when this snapshot matches another snapshot's month, owned game count,
     * and rounded financial totals (ignoring timestamp differences).
     */
    fun hasSameMetricsAs(other: CollectionValuationSnapshot?): Boolean {
        if (other == null) return false
        return monthKey.trim() == other.monthKey.trim() &&
            gameCount == other.gameCount &&
            sanitizeNonNegativeAmount(totalInvested) == sanitizeNonNegativeAmount(other.totalInvested) &&
            sanitizeNonNegativeAmount(totalEstimatedValue) == sanitizeNonNegativeAmount(other.totalEstimatedValue)
    }

    companion object {
        private val MONTH_KEY_REGEX = Regex("^(\\d{4})-(0[1-9]|1[0-2])$")
        private val FRENCH_SHORT_MONTHS = arrayOf(
            "Jan.", "Fév.", "Mar.", "Avr.", "Mai", "Juin",
            "Juil.", "Août", "Sep.", "Oct.", "Nov.", "Déc."
        )

        /**
         * Formats a timestamp in milliseconds into a canonical "YYYY-MM" document key.
         */
        fun formatMonthKey(timestampMillis: Long = System.currentTimeMillis()): String {
            return SimpleDateFormat("yyyy-MM", Locale.US).format(Date(timestampMillis))
        }

        /**
         * Formats a "YYYY-MM" key into an abbreviated French month/year label (e.g., "2026-12" -> "Déc. 26").
         */
        fun formatFrenchMonthLabel(monthKey: String): String {
            val match = MONTH_KEY_REGEX.matchEntire(monthKey.trim()) ?: return monthKey
            val year = match.groupValues[1]
            val monthIndex = match.groupValues[2].toInt() - 1
            val shortMonth = FRENCH_SHORT_MONTHS.getOrNull(monthIndex) ?: return monthKey
            val shortYear = year.takeLast(2)
            return "$shortMonth $shortYear"
        }

        /**
         * Aggregates active owned collection totals from a list of games
         * (Wishlist and Sold games are strictly excluded).
         */
        fun fromGames(
            games: List<GameItem>,
            timestampMillis: Long = System.currentTimeMillis()
        ): CollectionValuationSnapshot {
            val ownedGames = games.filter { it.isActiveCollectionGame }
            val totalInvested = ownedGames.sumOf { sanitizeNonNegativeAmount(it.purchasePrice) }
            val totalEstimated = ownedGames.sumOf { sanitizeNonNegativeAmount(it.estimatedValue) }
            return CollectionValuationSnapshot(
                monthKey = formatMonthKey(timestampMillis),
                timestamp = timestampMillis.coerceAtLeast(1L),
                gameCount = ownedGames.size,
                totalInvested = roundToTwoDecimals(totalInvested),
                totalEstimatedValue = roundToTwoDecimals(totalEstimated)
            )
        }

        private fun sanitizeNonNegativeAmount(value: Double): Double {
            if (!value.isFinite() || value < 0.0) return 0.0
            return roundToTwoDecimals(value)
        }

        private fun roundToTwoDecimals(value: Double): Double {
            return (value * 100.0).roundToLong() / 100.0
        }
    }
}
