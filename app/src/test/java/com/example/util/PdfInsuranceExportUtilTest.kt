package com.example.util

import com.example.data.model.GameItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class PdfInsuranceExportUtilTest {

    private val sampleGames = listOf(
        GameItem(
            id = "1",
            title = "Zelda: Ocarina of Time",
            platform = "Nintendo 64",
            isWishlist = false,
            purchasePrice = 45.0,
            estimatedValue = 95.0
        ),
        GameItem(
            id = "2",
            title = "Banjo-Kazooie",
            platform = "Nintendo 64",
            isWishlist = false,
            purchasePrice = 30.0,
            estimatedValue = 55.5
        ),
        GameItem(
            id = "3",
            title = "Final Fantasy VII",
            platform = "PlayStation",
            isWishlist = false,
            purchasePrice = 25.0,
            estimatedValue = 40.0
        ),
        GameItem(
            id = "4",
            title = "Conker's Bad Fur Day",
            platform = "Nintendo 64",
            isWishlist = true, // Wishlist game MUST be excluded from insurance dossier
            purchasePrice = 0.0,
            estimatedValue = 220.0
        )
    )

    @Test
    fun prepareInsuranceDossier_excludesWishlistAndComputesAccurateTotals() {
        val summary = PdfInsuranceExportUtil.prepareInsuranceDossier(
            allGames = sampleGames,
            selectedPlatform = "Toutes",
            generatedAtMillis = 1700000000000L
        )

        assertEquals("Toutes consoles", summary.scopeLabel)
        assertEquals(3, summary.totalGames)
        assertEquals(100.0, summary.totalInvested, 0.001)
        assertEquals(190.5, summary.totalEstimatedValue, 0.001)
        assertEquals(90.5, summary.netGain, 0.001)
        // Sorted by platform then title
        assertEquals(
            listOf("Banjo-Kazooie", "Zelda: Ocarina of Time", "Final Fantasy VII"),
            summary.games.map { it.title }
        )
    }

    @Test
    fun prepareInsuranceDossier_filtersBySelectedPlatform() {
        val summary = PdfInsuranceExportUtil.prepareInsuranceDossier(
            allGames = sampleGames,
            selectedPlatform = "Nintendo 64"
        )

        assertEquals("Console : Nintendo 64", summary.scopeLabel)
        assertEquals(2, summary.totalGames)
        assertEquals(75.0, summary.totalInvested, 0.001)
        assertEquals(150.5, summary.totalEstimatedValue, 0.001)
        assertEquals(75.5, summary.netGain, 0.001)
    }

    @Test
    fun calculateTotalPages_handlesSingleAndMultiPageCollections() {
        val firstCap = PdfInsuranceExportUtil.FIRST_PAGE_ROW_CAPACITY
        val nextCap = PdfInsuranceExportUtil.NEXT_PAGE_ROW_CAPACITY

        assertTrue(firstCap >= 5)
        assertTrue(nextCap >= firstCap)

        assertEquals(1, PdfInsuranceExportUtil.calculateTotalPages(0))
        assertEquals(1, PdfInsuranceExportUtil.calculateTotalPages(firstCap))
        assertEquals(2, PdfInsuranceExportUtil.calculateTotalPages(firstCap + 1))
        assertEquals(2, PdfInsuranceExportUtil.calculateTotalPages(firstCap + nextCap))
        assertEquals(3, PdfInsuranceExportUtil.calculateTotalPages(firstCap + nextCap + 1))
    }

    @Test
    fun generateDefaultFileName_matchesExpectedIsoDateFormat() {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.DECEMBER, 19, 10, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val fileName = PdfInsuranceExportUtil.generateDefaultFileName(cal.timeInMillis)
        assertEquals("GameDex_Dossier_Assurance_2026-12-19.pdf", fileName)
    }
}
