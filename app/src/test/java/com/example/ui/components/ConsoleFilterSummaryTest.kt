package com.example.ui.components

import com.example.data.model.GameItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConsoleFilterSummaryTest {

    private fun game(platform: String, completeness: String = "CIB"): GameItem =
        GameItem(
            title = "Test Game",
            platform = platform,
            completeness = completeness
        )

    @Test
    fun fromGames_computesTotalAndPerConsoleCountsSortedByCountDescThenAlpha() {
        val games = listOf(
            game("Sega Game Gear"),
            game("Nintendo Switch"),
            game("Nintendo Switch"),
            game("PlayStation 2"),
            game("PlayStation 2"),
            game("Atari 2600"),
            game("Nintendo Switch")
        )

        val summary = ConsoleFilterSummary.fromGames(games)

        assertEquals(7, summary.totalCount)
        assertEquals(
            listOf(
                ConsoleCount("Nintendo Switch", 3),
                ConsoleCount("PlayStation 2", 2),
                ConsoleCount("Atari 2600", 1),
                ConsoleCount("Sega Game Gear", 1)
            ),
            summary.consoleCounts
        )
        assertEquals(7, summary.countFor(ConsoleFilterSummary.ALL_PLATFORMS))
        assertEquals(3, summary.countFor("Nintendo Switch"))
        assertEquals(2, summary.countFor("playstation 2"))
        assertEquals(0, summary.countFor("Xbox 360"))
    }

    @Test
    fun fromGames_intersectsWithCompletenessFilter() {
        val games = listOf(
            game("Sega Game Gear", "Loose"),
            game("Sega Game Gear", "CIB"),
            game("Nintendo Switch", "CIB"),
            game("Nintendo Switch", "Neuf scellé"),
            game("PlayStation 2", "Boîte sans notice")
        )

        val cibSummary = ConsoleFilterSummary.fromGames(games, completenessFilter = "CIB")
        assertEquals(2, cibSummary.totalCount)
        assertEquals(
            listOf(
                ConsoleCount("Nintendo Switch", 1),
                ConsoleCount("Sega Game Gear", 1)
            ),
            cibSummary.consoleCounts
        )
        assertEquals(0, cibSummary.countFor("PlayStation 2"))

        val looseSummary = ConsoleFilterSummary.fromGames(games, completenessFilter = "Loose")
        assertEquals(1, looseSummary.totalCount)
        assertEquals(listOf(ConsoleCount("Sega Game Gear", 1)), looseSummary.consoleCounts)
    }

    @Test
    fun fromGames_mergesCaseInsensitivePlatformsAndIgnoresBlankPlatforms() {
        val games = listOf(
            game("  PS2 "),
            game("ps2"),
            game("   "),
            game("")
        )

        val summary = ConsoleFilterSummary.fromGames(games)

        assertEquals(4, summary.totalCount)
        assertEquals(listOf(ConsoleCount("PS2", 2)), summary.consoleCounts)
        assertEquals(2, summary.countFor("ps2"))
    }

    @Test
    fun fromGames_handlesEmptyList() {
        val summary = ConsoleFilterSummary.fromGames(emptyList())
        assertEquals(0, summary.totalCount)
        assertTrue(summary.consoleCounts.isEmpty())
        assertEquals(0, summary.countFor(ConsoleFilterSummary.ALL_PLATFORMS))
    }
}
