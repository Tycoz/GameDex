package com.example.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class CollectionValuationSnapshotTest {

    @Test
    fun fromGames_strictlyExcludesWishlistAndSumsOwnedValues() {
        val games = listOf(
            GameItem(
                id = "1",
                title = "Super Mario 64",
                platform = "Nintendo 64",
                isWishlist = false,
                purchasePrice = 35.50,
                estimatedValue = 72.25
            ),
            GameItem(
                id = "2",
                title = "Chrono Trigger",
                platform = "Super Nintendo",
                isWishlist = false,
                purchasePrice = 120.00,
                estimatedValue = 260.40
            ),
            GameItem(
                id = "3",
                title = "Panzer Dragoon Saga",
                platform = "Sega Saturn",
                isWishlist = true, // MUST be excluded
                purchasePrice = 500.00,
                estimatedValue = 950.00
            )
        )

        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.DECEMBER, 15, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val snapshot = CollectionValuationSnapshot.fromGames(games, cal.timeInMillis)

        assertEquals("2026-12", snapshot.monthKey)
        assertEquals(cal.timeInMillis, snapshot.timestamp)
        assertEquals(2, snapshot.gameCount)
        assertEquals(155.50, snapshot.totalInvested, 0.001)
        assertEquals(332.65, snapshot.totalEstimatedValue, 0.001)
    }

    @Test
    fun formatFrenchMonthLabel_formatsMonthsCorrectly() {
        assertEquals("Jan. 27", CollectionValuationSnapshot.formatFrenchMonthLabel("2027-01"))
        assertEquals("Fév. 26", CollectionValuationSnapshot.formatFrenchMonthLabel("2026-02"))
        assertEquals("Août 26", CollectionValuationSnapshot.formatFrenchMonthLabel("2026-08"))
        assertEquals("Déc. 26", CollectionValuationSnapshot.formatFrenchMonthLabel("2026-12"))
        assertEquals("invalid", CollectionValuationSnapshot.formatFrenchMonthLabel("invalid"))
    }

    @Test
    fun toFirestoreMap_containsExactAllowedSchemaKeysAndSanitizesNegativeNumbers() {
        val snapshot = CollectionValuationSnapshot(
            monthKey = "2026-12",
            timestamp = 1797336000000L,
            gameCount = -3,
            totalInvested = -10.0,
            totalEstimatedValue = Double.NaN
        )

        val map = snapshot.toFirestoreMap()
        assertEquals(
            setOf("monthKey", "timestamp", "gameCount", "totalInvested", "totalEstimatedValue"),
            map.keys
        )
        assertEquals("2026-12", map["monthKey"])
        assertEquals(0, map["gameCount"])
        assertEquals(0.0, map["totalInvested"] as Double, 0.001)
        assertEquals(0.0, map["totalEstimatedValue"] as Double, 0.001)
        assertTrue((map["timestamp"] as Long) > 0L)
    }

    @Test
    fun hasSameMetricsAs_ignoresTimestampAndDetectsCollectionChanges() {
        val base = CollectionValuationSnapshot(
            monthKey = "2026-12",
            timestamp = 1_000_000L,
            gameCount = 133,
            totalInvested = 2242.00,
            totalEstimatedValue = 7710.40
        )
        val sameDifferentTimestamp = base.copy(timestamp = 2_000_000L)
        val changedCount = base.copy(gameCount = 132)
        val changedInvested = base.copy(totalInvested = 2280.00)
        val changedEstimated = base.copy(totalEstimatedValue = 7760.40)
        val differentMonth = base.copy(monthKey = "2027-01")

        assertTrue(base.hasSameMetricsAs(sameDifferentTimestamp))
        assertEquals(false, base.hasSameMetricsAs(null))
        assertEquals(false, base.hasSameMetricsAs(changedCount))
        assertEquals(false, base.hasSameMetricsAs(changedInvested))
        assertEquals(false, base.hasSameMetricsAs(changedEstimated))
        assertEquals(false, base.hasSameMetricsAs(differentMonth))
    }
}
