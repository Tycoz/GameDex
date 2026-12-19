package com.example.widget

import com.example.data.model.GameItem
import com.example.data.model.PlayStatus
import com.example.data.model.SaleStatus
import com.example.util.CurrencyFormatUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetSnapshotFormatterTest {

    @Test
    fun fromGames_computesActiveOwnedTotalsAndSelectsFirstPlayingGame() {
        val games = listOf(
            GameItem(
                id = "wish_playing",
                title = "Metroid Prime 4",
                platform = "Nintendo Switch",
                isWishlist = true,
                playStatus = PlayStatus.PLAYING.name,
                estimatedValue = 65.0
            ),
            GameItem(
                id = "sold_playing",
                title = "Final Fantasy VII",
                platform = "PlayStation",
                isWishlist = false,
                saleStatus = SaleStatus.SOLD.name,
                playStatus = PlayStatus.PLAYING.name,
                estimatedValue = 90.0
            ),
            GameItem(
                id = "owned_completed",
                title = "Chrono Trigger",
                platform = "Super Nintendo",
                isWishlist = false,
                playStatus = PlayStatus.COMPLETED.name,
                estimatedValue = 250.50
            ),
            GameItem(
                id = "owned_playing_first",
                title = "The Legend of Zelda: Tears of the Kingdom",
                platform = "Nintendo Switch",
                isWishlist = false,
                playStatus = PlayStatus.PLAYING.name,
                estimatedValue = 54.50
            ),
            GameItem(
                id = "owned_playing_second",
                title = "Hollow Knight",
                platform = "PlayStation 4",
                isWishlist = false,
                playStatus = PlayStatus.PLAYING.name,
                estimatedValue = 35.00
            ),
            GameItem(
                id = "owned_invalid_price",
                title = "Tetris",
                platform = "Game Boy",
                isWishlist = false,
                playStatus = PlayStatus.TO_PLAY.name,
                estimatedValue = Double.NaN
            )
        )

        val snapshot = WidgetSnapshotFormatter.fromGames(games, nowMillis = 1_700_000_000_000L)

        assertEquals(4, snapshot.totalGamesCount)
        assertEquals(340.0, snapshot.totalEstimatedValue, 0.001)
        assertEquals("The Legend of Zelda: Tears of the Kingdom", snapshot.currentPlayingTitle)
        assertEquals("Nintendo Switch", snapshot.currentPlayingPlatform)
        assertEquals(1_700_000_000_000L, snapshot.updatedAt)
        assertTrue(WidgetSnapshotFormatter.hasCurrentPlayingGame(snapshot))
    }

    @Test
    fun fromGames_supportsLegacyEnCoursStatusFallback() {
        val games = listOf(
            GameItem(
                id = "legacy",
                title = "Super Mario 64",
                platform = "Nintendo 64",
                playStatus = PlayStatus.NONE.name,
                status = "En cours",
                estimatedValue = 75.0
            )
        )

        val snapshot = WidgetSnapshotFormatter.fromGames(games, nowMillis = 1234L)

        assertEquals(1, snapshot.totalGamesCount)
        assertEquals(75.0, snapshot.totalEstimatedValue, 0.001)
        assertEquals("Super Mario 64", snapshot.currentPlayingTitle)
        assertEquals("Nintendo 64", snapshot.currentPlayingPlatform)
    }

    @Test
    fun fromGames_returnsEmptyPlayingFieldsWhenNoActiveGameIsPlaying() {
        val games = listOf(
            GameItem(
                id = "g1",
                title = "Celeste",
                platform = "Nintendo Switch",
                playStatus = PlayStatus.COMPLETED.name,
                estimatedValue = 40.0
            ),
            GameItem(
                id = "g2",
                title = "Hades",
                platform = "PlayStation 5",
                playStatus = PlayStatus.TO_PLAY.name,
                estimatedValue = 30.0
            )
        )

        val snapshot = WidgetSnapshotFormatter.fromGames(games)

        assertEquals(2, snapshot.totalGamesCount)
        assertEquals(70.0, snapshot.totalEstimatedValue, 0.001)
        assertEquals("", snapshot.currentPlayingTitle)
        assertEquals("", snapshot.currentPlayingPlatform)
        assertFalse(WidgetSnapshotFormatter.hasCurrentPlayingGame(snapshot))
        assertEquals(
            WidgetSnapshotFormatter.EMPTY_PLAYING_LABEL,
            WidgetSnapshotFormatter.formatCurrentPlayingLine(snapshot)
        )
    }

    @Test
    fun formattingHelpers_produceExpectedFrenchDisplayStrings() {
        assertEquals("0 jeu possédé", WidgetSnapshotFormatter.formatGamesCountLabel(0))
        assertEquals("1 jeu possédé", WidgetSnapshotFormatter.formatGamesCountLabel(1))
        assertEquals("12 jeux possédés", WidgetSnapshotFormatter.formatGamesCountLabel(12))

        assertEquals("0 jeu", WidgetSnapshotFormatter.formatCompactGamesCountLabel(0))
        assertEquals("1 jeu", WidgetSnapshotFormatter.formatCompactGamesCountLabel(1))
        assertEquals("42 jeux", WidgetSnapshotFormatter.formatCompactGamesCountLabel(42))

        assertEquals(
            CurrencyFormatUtil.formatEuro(1234.50),
            WidgetSnapshotFormatter.formatEstimatedValue(1234.50)
        )
        assertEquals(
            CurrencyFormatUtil.formatEuro(0.0),
            WidgetSnapshotFormatter.formatEstimatedValue(-10.0)
        )

        assertEquals(
            "Persona 5 Royal • PS5",
            WidgetSnapshotFormatter.formatCurrentPlayingLine(
                WidgetSnapshot(currentPlayingTitle = "Persona 5 Royal", currentPlayingPlatform = "PS5")
            )
        )
        assertEquals(
            "Persona 5 Royal",
            WidgetSnapshotFormatter.formatCurrentPlayingLine(
                WidgetSnapshot(currentPlayingTitle = "Persona 5 Royal", currentPlayingPlatform = "  ")
            )
        )
        assertEquals(
            "Aucun jeu en cours",
            WidgetSnapshotFormatter.formatCurrentPlayingLine(WidgetSnapshot())
        )
    }

    @Test
    fun hasSameDisplayData_detectsVisibleChangesAndIgnoresTimestamp() {
        val base = WidgetSnapshot(
            totalGamesCount = 10,
            totalEstimatedValue = 450.0,
            currentPlayingTitle = "Pikmin 4",
            currentPlayingPlatform = "Nintendo Switch",
            updatedAt = 100L
        )
        val sameDifferentTimestamp = base.copy(updatedAt = 999L)
        val differentValue = base.copy(totalEstimatedValue = 455.0)
        val differentPlaying = base.copy(currentPlayingTitle = "Mario Wonder")

        assertTrue(WidgetSnapshotFormatter.hasSameDisplayData(base, sameDifferentTimestamp))
        assertFalse(WidgetSnapshotFormatter.hasSameDisplayData(base, differentValue))
        assertFalse(WidgetSnapshotFormatter.hasSameDisplayData(base, differentPlaying))
    }
}
