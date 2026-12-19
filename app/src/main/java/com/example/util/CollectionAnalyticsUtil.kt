package com.example.util

import com.example.data.model.GameItem
import com.example.data.model.PlayStatus
import com.example.ui.SortOrder

enum class SpecialStatusFilter(val label: String) {
    ACTIVE("Collection active"),
    LOANED("Jeux prêtés"),
    FOR_SALE_OR_TRADE("À vendre / Échanger"),
    SOLD("Vendus")
}

enum class QualityAuditFilter(val label: String) {
    MISSING_COVER("Sans jaquette"),
    MISSING_BARCODE("Sans code-barres"),
    MISSING_PURCHASE_PRICE("Sans prix d'achat"),
    MISSING_ESTIMATED_VALUE("Sans cote estimée")
}

data class QualityAuditCounts(
    val missingCover: Int = 0,
    val missingBarcode: Int = 0,
    val missingPurchasePrice: Int = 0,
    val missingEstimatedValue: Int = 0
) {
    fun countFor(filter: QualityAuditFilter): Int = when (filter) {
        QualityAuditFilter.MISSING_COVER -> missingCover
        QualityAuditFilter.MISSING_BARCODE -> missingBarcode
        QualityAuditFilter.MISSING_PURCHASE_PRICE -> missingPurchasePrice
        QualityAuditFilter.MISSING_ESTIMATED_VALUE -> missingEstimatedValue
    }
}

data class CollectionFilterCriteria(
    val searchQuery: String = "",
    val platform: String = "Toutes",
    val completeness: String = "Toutes",
    val playStatus: PlayStatus? = null,
    val specialStatus: SpecialStatusFilter = SpecialStatusFilter.ACTIVE,
    val qualityAuditFilter: QualityAuditFilter? = null,
    val sortOrder: SortOrder = SortOrder.TITLE_ASC
) {
    val activeAdvancedCount: Int
        get() = (if (playStatus != null) 1 else 0) +
            (if (specialStatus != SpecialStatusFilter.ACTIVE) 1 else 0) +
            (if (qualityAuditFilter != null) 1 else 0)

    val hasAnyFilter: Boolean
        get() = searchQuery.isNotBlank() ||
            platform != "Toutes" ||
            completeness != "Toutes" ||
            activeAdvancedCount > 0
}

data class CollectionStatsSummary(
    val activeCollectionGames: List<GameItem>,
    val wishlistGames: List<GameItem>,
    val soldGames: List<GameItem>,
    val forSaleGames: List<GameItem>,
    val loanedGamesCount: Int,
    val totalEstimatedValue: Double,
    val totalInvested: Double,
    val theoreticalNetGain: Double,
    val theoreticalGainPercent: Double,
    val wishlistEstimatedBudget: Double,
    val totalSalesProceeds: Double,
    val totalSoldPurchaseCost: Double,
    val realizedNetGain: Double,
    val realizedGainPercent: Double,
    val backlogCounts: Map<PlayStatus, Int>
) {
    val hasSalesOrTradeActivity: Boolean
        get() = soldGames.isNotEmpty() || forSaleGames.isNotEmpty()
}

object CollectionAnalyticsUtil {

    private val TITLE_ASC_COMPARATOR: Comparator<GameItem> =
        compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }

    fun filterBySpecialStatus(
        games: List<GameItem>,
        specialStatus: SpecialStatusFilter
    ): List<GameItem> = when (specialStatus) {
        SpecialStatusFilter.ACTIVE -> games.filter { it.isActiveCollectionGame }
        SpecialStatusFilter.LOANED -> games.filter { it.isLoaned }
        SpecialStatusFilter.FOR_SALE_OR_TRADE -> games.filter { it.isForSaleOrTrade }
        SpecialStatusFilter.SOLD -> games.filter { it.isSold }
    }

    fun matchesQualityAuditFilter(
        game: GameItem,
        filter: QualityAuditFilter
    ): Boolean = when (filter) {
        QualityAuditFilter.MISSING_COVER -> game.coverUrl.isBlank()
        QualityAuditFilter.MISSING_BARCODE -> game.barcode.isBlank()
        QualityAuditFilter.MISSING_PURCHASE_PRICE -> !game.purchasePrice.isFinite() || game.purchasePrice <= 0.0
        QualityAuditFilter.MISSING_ESTIMATED_VALUE -> !game.estimatedValue.isFinite() || game.estimatedValue <= 0.0
    }

    fun computeQualityAuditCounts(games: List<GameItem>): QualityAuditCounts {
        val ownedActive = games.filter { it.isActiveCollectionGame }
        return QualityAuditCounts(
            missingCover = ownedActive.count { matchesQualityAuditFilter(it, QualityAuditFilter.MISSING_COVER) },
            missingBarcode = ownedActive.count { matchesQualityAuditFilter(it, QualityAuditFilter.MISSING_BARCODE) },
            missingPurchasePrice = ownedActive.count { matchesQualityAuditFilter(it, QualityAuditFilter.MISSING_PURCHASE_PRICE) },
            missingEstimatedValue = ownedActive.count { matchesQualityAuditFilter(it, QualityAuditFilter.MISSING_ESTIMATED_VALUE) }
        )
    }

    fun filterAndSortCollection(
        games: List<GameItem>,
        criteria: CollectionFilterCriteria
    ): List<GameItem> {
        val trimmedQuery = criteria.searchQuery.trim()
        val hasQuery = trimmedQuery.isNotEmpty()
        val hasPlatformFilter = criteria.platform != "Toutes"
        val hasCompletenessFilter = criteria.completeness != "Toutes"

        val baseList = filterBySpecialStatus(games, criteria.specialStatus)

        val filtered = baseList.filter { game ->
            val matchesQuery = !hasQuery ||
                game.title.contains(trimmedQuery, ignoreCase = true) ||
                game.platform.contains(trimmedQuery, ignoreCase = true) ||
                game.publisher.contains(trimmedQuery, ignoreCase = true) ||
                game.barcode.contains(trimmedQuery, ignoreCase = true) ||
                game.loanedTo.contains(trimmedQuery, ignoreCase = true) ||
                game.provenance.contains(trimmedQuery, ignoreCase = true) ||
                game.storageLocation.contains(trimmedQuery, ignoreCase = true)

            val matchesPlatform = !hasPlatformFilter ||
                game.platform.equals(criteria.platform, ignoreCase = true)

            val matchesCompleteness = !hasCompletenessFilter ||
                game.completeness.equals(criteria.completeness, ignoreCase = true)

            val matchesPlayStatus = criteria.playStatus == null ||
                game.resolvedPlayStatus == criteria.playStatus

            val matchesQualityAudit = criteria.qualityAuditFilter == null ||
                matchesQualityAuditFilter(game, criteria.qualityAuditFilter)

            matchesQuery && matchesPlatform && matchesCompleteness && matchesPlayStatus && matchesQualityAudit
        }

        if (filtered.size <= 1) return filtered
        return when (criteria.sortOrder) {
            SortOrder.TITLE_ASC -> filtered.sortedWith(TITLE_ASC_COMPARATOR)
            SortOrder.VALUE_DESC -> filtered.sortedByDescending {
                if (criteria.specialStatus == SpecialStatusFilter.SOLD) {
                    it.soldPrice ?: it.estimatedValue
                } else {
                    it.estimatedValue
                }
            }
            SortOrder.RATING_DESC -> filtered.sortedByDescending { it.rating }
            SortOrder.YEAR_DESC -> filtered.sortedByDescending { it.releaseYear }
            SortOrder.RECENT_ADDED -> filtered.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    fun computeStatsSummary(allGames: List<GameItem>): CollectionStatsSummary {
        val activeCollection = allGames.filter { it.isActiveCollectionGame }
        val wishlist = allGames.filter { it.isWishlist }
        val sold = allGames.filter { it.isSold }
        val forSale = allGames.filter { it.isForSaleOrTrade }
        val loanedCount = activeCollection.count { it.isLoaned }

        val totalEstValue = activeCollection.sumOf { safeAmount(it.estimatedValue) }
        val totalInvested = activeCollection.sumOf { safeAmount(it.purchasePrice) }
        val theoreticalGain = totalEstValue - totalInvested
        val theoreticalGainPct = if (totalInvested > 0.0) {
            (theoreticalGain / totalInvested) * 100.0
        } else {
            0.0
        }

        val wishlistBudget = wishlist.sumOf { safeAmount(it.estimatedValue) }

        val totalSalesProceeds = sold.sumOf { safeAmount(it.soldPrice ?: 0.0) }
        val totalSoldPurchaseCost = sold.sumOf { safeAmount(it.purchasePrice) }
        val realizedNetGain = totalSalesProceeds - totalSoldPurchaseCost
        val realizedGainPct = if (totalSoldPurchaseCost > 0.0) {
            (realizedNetGain / totalSoldPurchaseCost) * 100.0
        } else {
            0.0
        }

        val backlogCounts = LinkedHashMap<PlayStatus, Int>()
        PlayStatus.filterOptions().forEach { status ->
            backlogCounts[status] = activeCollection.count { it.resolvedPlayStatus == status }
        }

        return CollectionStatsSummary(
            activeCollectionGames = activeCollection,
            wishlistGames = wishlist,
            soldGames = sold,
            forSaleGames = forSale,
            loanedGamesCount = loanedCount,
            totalEstimatedValue = totalEstValue,
            totalInvested = totalInvested,
            theoreticalNetGain = theoreticalGain,
            theoreticalGainPercent = theoreticalGainPct,
            wishlistEstimatedBudget = wishlistBudget,
            totalSalesProceeds = totalSalesProceeds,
            totalSoldPurchaseCost = totalSoldPurchaseCost,
            realizedNetGain = realizedNetGain,
            realizedGainPercent = realizedGainPct,
            backlogCounts = backlogCounts
        )
    }

    private fun safeAmount(value: Double): Double {
        return if (value.isFinite() && value >= 0.0) value else 0.0
    }
}
