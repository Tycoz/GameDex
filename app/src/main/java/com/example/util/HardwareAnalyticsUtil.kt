package com.example.util

import com.example.data.model.GameItem
import com.example.data.model.HardwareCategory
import com.example.data.model.HardwareItem

data class HardwareStatsSummary(
    val totalCount: Int,
    val consolesCount: Int,
    val controllersCount: Int,
    val accessoriesCount: Int,
    val moddedCount: Int,
    val boxedCount: Int,
    val totalInvested: Double,
    val totalEstimatedValue: Double,
    val netGain: Double,
    val gainPercent: Double
) {
    val hasHardware: Boolean
        get() = totalCount > 0
}

data class CombinedWealthSummary(
    val gamesInvested: Double,
    val gamesEstimatedValue: Double,
    val hardwareInvested: Double,
    val hardwareEstimatedValue: Double,
    val globalInvested: Double,
    val globalEstimatedValue: Double,
    val globalNetGain: Double,
    val globalGainPercent: Double
)

object HardwareAnalyticsUtil {

    private val HARDWARE_NAME_COMPARATOR: Comparator<HardwareItem> =
        compareBy<HardwareItem, String>(String.CASE_INSENSITIVE_ORDER) { it.platform.ifBlank { "zzz" } }
            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }

    /**
     * Filters hardware by optional category and instant search query matching
     * name, platform, variant, limited edition name, serial number, modifications, provenance, or storage location.
     */
    fun filterHardware(
        items: List<HardwareItem>,
        searchQuery: String = "",
        selectedCategory: HardwareCategory? = null
    ): List<HardwareItem> {
        val trimmed = searchQuery.trim()
        val hasQuery = trimmed.isNotEmpty()

        return items.filter { item ->
            val categoryMatches = selectedCategory == null || item.resolvedCategory == selectedCategory
            val queryMatches = !hasQuery ||
                item.name.contains(trimmed, ignoreCase = true) ||
                item.platform.contains(trimmed, ignoreCase = true) ||
                item.variant.contains(trimmed, ignoreCase = true) ||
                item.limitedEditionName.contains(trimmed, ignoreCase = true) ||
                item.serialNumber.contains(trimmed, ignoreCase = true) ||
                item.modifications.contains(trimmed, ignoreCase = true) ||
                item.provenance.contains(trimmed, ignoreCase = true) ||
                item.storageLocation.contains(trimmed, ignoreCase = true)
            categoryMatches && queryMatches
        }.sortedWith(HARDWARE_NAME_COMPARATOR)
    }

    fun computeHardwareStats(items: List<HardwareItem>): HardwareStatsSummary {
        val consoles = items.count { it.resolvedCategory == HardwareCategory.CONSOLE }
        val controllers = items.count { it.resolvedCategory == HardwareCategory.CONTROLLER }
        val accessories = items.count { it.resolvedCategory == HardwareCategory.ACCESSORY }
        val modded = items.count { it.isModded }
        val boxed = items.count { it.hasBox }

        val totalInvested = items.sumOf { safeAmount(it.purchasePrice) }
        val totalEstimated = items.sumOf { safeAmount(it.estimatedValue) }
        val netGain = totalEstimated - totalInvested
        val gainPct = if (totalInvested > 0.0) (netGain / totalInvested) * 100.0 else 0.0

        return HardwareStatsSummary(
            totalCount = items.size,
            consolesCount = consoles,
            controllersCount = controllers,
            accessoriesCount = accessories,
            moddedCount = modded,
            boxedCount = boxed,
            totalInvested = totalInvested,
            totalEstimatedValue = totalEstimated,
            netGain = netGain,
            gainPercent = gainPct
        )
    }

    /**
     * Combines active owned game collection totals (excluding Wishlist and Sold games)
     * with hardware inventory totals into a global wealth summary.
     */
    fun computeCombinedWealth(
        allGames: List<GameItem>,
        hardwareItems: List<HardwareItem>
    ): CombinedWealthSummary {
        val gameSummary = CollectionAnalyticsUtil.computeStatsSummary(allGames)
        val hardwareSummary = computeHardwareStats(hardwareItems)

        val globalInvested = gameSummary.totalInvested + hardwareSummary.totalInvested
        val globalEstimated = gameSummary.totalEstimatedValue + hardwareSummary.totalEstimatedValue
        val globalNetGain = globalEstimated - globalInvested
        val globalGainPct = if (globalInvested > 0.0) (globalNetGain / globalInvested) * 100.0 else 0.0

        return CombinedWealthSummary(
            gamesInvested = gameSummary.totalInvested,
            gamesEstimatedValue = gameSummary.totalEstimatedValue,
            hardwareInvested = hardwareSummary.totalInvested,
            hardwareEstimatedValue = hardwareSummary.totalEstimatedValue,
            globalInvested = globalInvested,
            globalEstimatedValue = globalEstimated,
            globalNetGain = globalNetGain,
            globalGainPercent = globalGainPct
        )
    }

    private fun safeAmount(value: Double?): Double {
        if (value == null || !value.isFinite() || value < 0.0) return 0.0
        return value
    }
}
