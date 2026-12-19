package com.example.util

import com.example.data.model.CollectionValuationSnapshot
import com.example.data.model.EditionType
import com.example.data.model.GameItem
import com.example.data.model.PlayStatus
import com.example.data.model.SaleStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CollectionAnalyticsUtilTest {

    private val activeMastered = GameItem(
        id = "1",
        title = "Chrono Trigger",
        platform = "Super Nintendo",
        isWishlist = false,
        purchasePrice = 80.0,
        estimatedValue = 250.0,
        playStatus = PlayStatus.MASTERED.name,
        saleStatus = SaleStatus.KEEP.name,
        editionType = EditionType.COLLECTOR.name,
        provenance = "Boutique",
        storageLocation = "Vitrine"
    )

    private val activeLoanedPlaying = GameItem(
        id = "2",
        title = "Metroid Prime",
        platform = "GameCube",
        isWishlist = false,
        purchasePrice = 30.0,
        estimatedValue = 65.0,
        playStatus = PlayStatus.PLAYING.name,
        loanedTo = "Lucas",
        loanedDate = "10/05/2026",
        saleStatus = SaleStatus.KEEP.name,
        storageLocation = "Étagère"
    )

    private val activeForSaleToPlay = GameItem(
        id = "3",
        title = "Mario Kart Double Dash",
        platform = "GameCube",
        isWishlist = false,
        purchasePrice = 20.0,
        estimatedValue = 50.0,
        playStatus = PlayStatus.TO_PLAY.name,
        saleStatus = SaleStatus.FOR_SALE_OR_TRADE.name,
        provenance = "Brocante"
    )

    private val soldCopy = GameItem(
        id = "4",
        title = "Silent Hill 2",
        platform = "PlayStation 2",
        isWishlist = false,
        purchasePrice = 40.0,
        estimatedValue = 110.0,
        playStatus = PlayStatus.COMPLETED.name,
        saleStatus = SaleStatus.SOLD.name,
        soldPrice = 95.0,
        soldDate = "01/06/2026"
    )

    private val soldCopyLoss = GameItem(
        id = "5",
        title = "Fifa 2005",
        platform = "PlayStation 2",
        isWishlist = false,
        purchasePrice = 10.0,
        estimatedValue = 5.0,
        saleStatus = SaleStatus.SOLD.name,
        soldPrice = 5.0,
        soldDate = "02/06/2026"
    )

    private val wishlistItem = GameItem(
        id = "6",
        title = "EarthBound",
        platform = "Super Nintendo",
        isWishlist = true,
        purchasePrice = 0.0,
        estimatedValue = 300.0
    )

    private val legacyCompletedGame = GameItem(
        id = "7",
        title = "Super Mario 64",
        platform = "Nintendo 64",
        isWishlist = false,
        purchasePrice = 25.0,
        estimatedValue = 70.0,
        status = "Terminé",
        playStatus = PlayStatus.NONE.name
    )

    private val allGames = listOf(
        activeMastered,
        activeLoanedPlaying,
        activeForSaleToPlay,
        soldCopy,
        soldCopyLoss,
        wishlistItem,
        legacyCompletedGame
    )

    @Test
    fun filterAndSortCollection_excludesSoldByDefault() {
        val result = CollectionAnalyticsUtil.filterAndSortCollection(
            games = allGames,
            criteria = CollectionFilterCriteria(specialStatus = SpecialStatusFilter.ACTIVE)
        )

        val ids = result.map { it.id }
        assertEquals(4, result.size)
        assertTrue(ids.containsAll(listOf("1", "2", "3", "7")))
        assertFalse("Sold games must be excluded from active view", ids.contains("4"))
        assertFalse("Sold games must be excluded from active view", ids.contains("5"))
        assertFalse("Wishlist must be excluded", ids.contains("6"))
    }

    @Test
    fun filterAndSortCollection_filtersByPlayStatusIncludingLegacyFallback() {
        val playing = CollectionAnalyticsUtil.filterAndSortCollection(
            games = allGames,
            criteria = CollectionFilterCriteria(playStatus = PlayStatus.PLAYING)
        )
        assertEquals(listOf("2"), playing.map { it.id })

        val mastered = CollectionAnalyticsUtil.filterAndSortCollection(
            games = allGames,
            criteria = CollectionFilterCriteria(playStatus = PlayStatus.MASTERED)
        )
        assertEquals(listOf("1"), mastered.map { it.id })

        val completed = CollectionAnalyticsUtil.filterAndSortCollection(
            games = allGames,
            criteria = CollectionFilterCriteria(playStatus = PlayStatus.COMPLETED)
        )
        // Only legacy active game #7 is returned in ACTIVE mode; sold completed #4 is excluded
        assertEquals(listOf("7"), completed.map { it.id })
    }

    @Test
    fun filterAndSortCollection_filtersLoanedForSaleAndSold() {
        val loaned = CollectionAnalyticsUtil.filterAndSortCollection(
            games = allGames,
            criteria = CollectionFilterCriteria(specialStatus = SpecialStatusFilter.LOANED)
        )
        assertEquals(listOf("2"), loaned.map { it.id })

        val forSale = CollectionAnalyticsUtil.filterAndSortCollection(
            games = allGames,
            criteria = CollectionFilterCriteria(specialStatus = SpecialStatusFilter.FOR_SALE_OR_TRADE)
        )
        assertEquals(listOf("3"), forSale.map { it.id })

        val sold = CollectionAnalyticsUtil.filterAndSortCollection(
            games = allGames,
            criteria = CollectionFilterCriteria(specialStatus = SpecialStatusFilter.SOLD)
        )
        assertEquals(setOf("4", "5"), sold.map { it.id }.toSet())
    }

    @Test
    fun computeStatsSummary_separatesTheoreticalValuationFromRealizedNetGain() {
        val summary = CollectionAnalyticsUtil.computeStatsSummary(allGames)

        // Active owned: #1 (80/250), #2 (30/65), #3 (20/50), #7 (25/70)
        assertEquals(4, summary.activeCollectionGames.size)
        assertEquals(155.0, summary.totalInvested, 0.001)
        assertEquals(435.0, summary.totalEstimatedValue, 0.001)
        assertEquals(280.0, summary.theoreticalNetGain, 0.001)
        assertEquals((280.0 / 155.0) * 100.0, summary.theoreticalGainPercent, 0.01)

        // Sold copies: #4 (cost 40, sold 95) + #5 (cost 10, sold 5) => proceeds 100, cost 50, realized gain +50 (+100%)
        assertEquals(2, summary.soldGames.size)
        assertEquals(1, summary.forSaleGames.size)
        assertEquals(1, summary.loanedGamesCount)
        assertTrue(summary.hasSalesOrTradeActivity)
        assertEquals(100.0, summary.totalSalesProceeds, 0.001)
        assertEquals(50.0, summary.totalSoldPurchaseCost, 0.001)
        assertEquals(50.0, summary.realizedNetGain, 0.001)
        assertEquals(100.0, summary.realizedGainPercent, 0.01)

        // Backlog breakdown across active collection
        assertEquals(1, summary.backlogCounts[PlayStatus.TO_PLAY])
        assertEquals(1, summary.backlogCounts[PlayStatus.PLAYING])
        assertEquals(1, summary.backlogCounts[PlayStatus.COMPLETED])
        assertEquals(1, summary.backlogCounts[PlayStatus.MASTERED])
        assertEquals(0, summary.backlogCounts[PlayStatus.ABANDONED])
    }

    @Test
    fun soldGames_areExcludedFromValuationSnapshotsAndPdfInsurance() {
        val snapshot = CollectionValuationSnapshot.fromGames(allGames, timestampMillis = 1766100000000L)
        assertEquals(4, snapshot.gameCount)
        assertEquals(155.0, snapshot.totalInvested, 0.001)
        assertEquals(435.0, snapshot.totalEstimatedValue, 0.001)

        val insurance = PdfInsuranceExportUtil.prepareInsuranceDossier(allGames)
        assertEquals(4, insurance.totalGames)
        assertEquals(155.0, insurance.totalInvested, 0.001)
        assertEquals(435.0, insurance.totalEstimatedValue, 0.001)
        assertFalse(insurance.games.any { it.isSold })
    }

    @Test
    fun computeQualityAuditCounts_countsOnlyActiveOwnedGamesMissingMetadata() {
        val completeGame = GameItem(
            id = "q1",
            title = "Zelda: A Link to the Past",
            platform = "Super Nintendo",
            isWishlist = false,
            coverUrl = "https://example.com/zelda.jpg",
            barcode = "045496830106",
            purchasePrice = 45.0,
            estimatedValue = 120.0
        )
        val missingCoverAndBarcode = GameItem(
            id = "q2",
            title = "Super Metroid",
            platform = "Super Nintendo",
            isWishlist = false,
            coverUrl = "   ",
            barcode = "",
            purchasePrice = 60.0,
            estimatedValue = 150.0
        )
        val missingPrices = GameItem(
            id = "q3",
            title = "F-Zero",
            platform = "Super Nintendo",
            isWishlist = false,
            coverUrl = "file:///covers/fzero.jpg",
            barcode = "045496830021",
            purchasePrice = 0.0,
            estimatedValue = 0.0
        )
        val wishlistIncomplete = GameItem(
            id = "q4",
            title = "Hagane",
            platform = "Super Nintendo",
            isWishlist = true,
            coverUrl = "",
            barcode = "",
            purchasePrice = 0.0,
            estimatedValue = 0.0
        )
        val soldIncomplete = GameItem(
            id = "q5",
            title = "Pilotwings",
            platform = "Super Nintendo",
            isWishlist = false,
            saleStatus = SaleStatus.SOLD.name,
            coverUrl = "",
            barcode = "",
            purchasePrice = 0.0,
            estimatedValue = 0.0
        )

        val dataset = listOf(
            completeGame,
            missingCoverAndBarcode,
            missingPrices,
            wishlistIncomplete,
            soldIncomplete
        )

        val counts = CollectionAnalyticsUtil.computeQualityAuditCounts(dataset)
        assertEquals(1, counts.missingCover)
        assertEquals(1, counts.missingBarcode)
        assertEquals(1, counts.missingPurchasePrice)
        assertEquals(1, counts.missingEstimatedValue)
        assertEquals(1, counts.countFor(QualityAuditFilter.MISSING_COVER))
        assertEquals(1, counts.countFor(QualityAuditFilter.MISSING_BARCODE))
        assertEquals(1, counts.countFor(QualityAuditFilter.MISSING_PURCHASE_PRICE))
        assertEquals(1, counts.countFor(QualityAuditFilter.MISSING_ESTIMATED_VALUE))
    }

    @Test
    fun filterAndSortCollection_appliesQualityAuditFiltersAndUpdatesAdvancedCriteriaCount() {
        val completeGame = GameItem(
            id = "c1",
            title = "Castlevania",
            platform = "NES",
            isWishlist = false,
            coverUrl = "https://example.com/cv.jpg",
            barcode = "1234567890123",
            purchasePrice = 30.0,
            estimatedValue = 80.0
        )
        val noCover = GameItem(
            id = "c2",
            title = "Contra",
            platform = "NES",
            isWishlist = false,
            coverUrl = "",
            barcode = "9876543210987",
            purchasePrice = 25.0,
            estimatedValue = 70.0
        )
        val noBarcode = GameItem(
            id = "c3",
            title = "Mega Man 2",
            platform = "NES",
            isWishlist = false,
            coverUrl = "https://example.com/mm2.jpg",
            barcode = "  ",
            purchasePrice = 35.0,
            estimatedValue = 90.0
        )
        val noPurchasePrice = GameItem(
            id = "c4",
            title = "DuckTales",
            platform = "NES",
            isWishlist = false,
            coverUrl = "https://example.com/dt.jpg",
            barcode = "1112223334445",
            purchasePrice = 0.0,
            estimatedValue = 50.0
        )
        val noEstimatedValue = GameItem(
            id = "c5",
            title = "Kirby's Adventure",
            platform = "NES",
            isWishlist = false,
            coverUrl = "https://example.com/kirby.jpg",
            barcode = "5556667778889",
            purchasePrice = 20.0,
            estimatedValue = 0.0
        )
        val dataset = listOf(completeGame, noCover, noBarcode, noPurchasePrice, noEstimatedValue)

        val missingCoverCriteria = CollectionFilterCriteria(qualityAuditFilter = QualityAuditFilter.MISSING_COVER)
        assertEquals(1, missingCoverCriteria.activeAdvancedCount)
        assertTrue(missingCoverCriteria.hasAnyFilter)
        assertEquals(
            listOf("c2"),
            CollectionAnalyticsUtil.filterAndSortCollection(dataset, missingCoverCriteria).map { it.id }
        )

        assertEquals(
            listOf("c3"),
            CollectionAnalyticsUtil.filterAndSortCollection(
                dataset,
                CollectionFilterCriteria(qualityAuditFilter = QualityAuditFilter.MISSING_BARCODE)
            ).map { it.id }
        )
        assertEquals(
            listOf("c4"),
            CollectionAnalyticsUtil.filterAndSortCollection(
                dataset,
                CollectionFilterCriteria(qualityAuditFilter = QualityAuditFilter.MISSING_PURCHASE_PRICE)
            ).map { it.id }
        )
        assertEquals(
            listOf("c5"),
            CollectionAnalyticsUtil.filterAndSortCollection(
                dataset,
                CollectionFilterCriteria(qualityAuditFilter = QualityAuditFilter.MISSING_ESTIMATED_VALUE)
            ).map { it.id }
        )
    }
}
