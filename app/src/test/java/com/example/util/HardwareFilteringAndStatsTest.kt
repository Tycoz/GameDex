package com.example.util

import com.example.data.model.GameItem
import com.example.data.model.HardwareCategory
import com.example.data.model.HardwareItem
import com.example.data.model.SaleStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HardwareFilteringAndStatsTest {

    private val sampleHardware = listOf(
        HardwareItem(
            id = "hw1",
            name = "Sony PSP-1004",
            category = HardwareCategory.CONSOLE.name,
            platform = "PSP",
            variant = "Piano Black",
            hasBox = true,
            hasManual = true,
            hasOriginalCables = true,
            condition = "Très bon",
            serialNumber = "HC019283746",
            modifications = "CFW ARK-4 + Écran IPS",
            region = "PAL",
            purchasePrice = 65.0,
            estimatedValue = 130.0
        ),
        HardwareItem(
            id = "hw2",
            name = "DualSense Edge",
            category = HardwareCategory.CONTROLLER.name,
            platform = "PlayStation 5",
            variant = "Blanc",
            hasBox = true,
            condition = "Neuf",
            serialNumber = "F3240019822",
            modifications = "",
            region = "PAL",
            purchasePrice = 200.0,
            estimatedValue = 185.0
        ),
        HardwareItem(
            id = "hw3",
            name = "Adaptateur Game Boy Player",
            category = HardwareCategory.ACCESSORY.name,
            platform = "GameCube",
            variant = "Noir",
            hasBox = false,
            condition = "Bon",
            serialNumber = "GBP-99812",
            modifications = "Picoboot Swiss Boot",
            region = "NTSC-J",
            purchasePrice = 45.0,
            estimatedValue = 110.0
        ),
        HardwareItem(
            id = "hw4",
            name = "Nintendo Switch OLED",
            category = HardwareCategory.CONSOLE.name,
            platform = "Nintendo Switch",
            variant = "OLED",
            isLimitedEdition = true,
            limitedEditionName = "Édition Zelda Tears of the Kingdom",
            hasBox = true,
            condition = "Neuf",
            serialNumber = "XTJ10998877",
            modifications = "",
            region = "PAL",
            purchasePrice = 349.99,
            estimatedValue = 390.0
        )
    )

    @Test
    fun filterHardware_filtersByCategoryAccurately() {
        val consoles = HardwareAnalyticsUtil.filterHardware(
            items = sampleHardware,
            selectedCategory = HardwareCategory.CONSOLE
        )
        assertEquals(2, consoles.size)
        assertTrue(consoles.all { it.resolvedCategory == HardwareCategory.CONSOLE })

        val controllers = HardwareAnalyticsUtil.filterHardware(
            items = sampleHardware,
            selectedCategory = HardwareCategory.CONTROLLER
        )
        assertEquals(1, controllers.size)
        assertEquals("hw2", controllers.first().id)

        val accessories = HardwareAnalyticsUtil.filterHardware(
            items = sampleHardware,
            selectedCategory = HardwareCategory.ACCESSORY
        )
        assertEquals(1, accessories.size)
        assertEquals("hw3", accessories.first().id)
    }

    @Test
    fun filterHardware_searchesBySerialNumberAndModification() {
        val bySerial = HardwareAnalyticsUtil.filterHardware(
            items = sampleHardware,
            searchQuery = "HC01928"
        )
        assertEquals(1, bySerial.size)
        assertEquals("hw1", bySerial.first().id)

        val byMod = HardwareAnalyticsUtil.filterHardware(
            items = sampleHardware,
            searchQuery = "Picoboot"
        )
        assertEquals(1, byMod.size)
        assertEquals("hw3", byMod.first().id)

        val byLimitedEdition = HardwareAnalyticsUtil.filterHardware(
            items = sampleHardware,
            searchQuery = "Tears of the Kingdom"
        )
        assertEquals(1, byLimitedEdition.size)
        assertEquals("hw4", byLimitedEdition.first().id)
    }

    @Test
    fun computeHardwareStats_calculatesCountsAndFinancialTotals() {
        val stats = HardwareAnalyticsUtil.computeHardwareStats(sampleHardware)

        assertTrue(stats.hasHardware)
        assertEquals(4, stats.totalCount)
        assertEquals(2, stats.consolesCount)
        assertEquals(1, stats.controllersCount)
        assertEquals(1, stats.accessoriesCount)
        assertEquals(2, stats.moddedCount)
        assertEquals(3, stats.boxedCount)

        // 65 + 200 + 45 + 349.99 = 659.99
        assertEquals(659.99, stats.totalInvested, 0.01)
        // 130 + 185 + 110 + 390 = 815.00
        assertEquals(815.00, stats.totalEstimatedValue, 0.01)
        assertEquals(155.01, stats.netGain, 0.01)
    }

    @Test
    fun computeCombinedWealth_sumsActiveGamesAndHardware_excludingWishlistAndSold() {
        val games = listOf(
            GameItem(
                id = "g1",
                title = "Chrono Trigger",
                platform = "Super Nintendo",
                isWishlist = false,
                saleStatus = SaleStatus.KEEP.name,
                purchasePrice = 100.0,
                estimatedValue = 250.0
            ),
            GameItem(
                id = "g2",
                title = "Metroid Prime",
                platform = "GameCube",
                isWishlist = false,
                saleStatus = SaleStatus.FOR_SALE_OR_TRADE.name,
                purchasePrice = 40.0,
                estimatedValue = 70.0
            ),
            GameItem(
                id = "g3",
                title = "Jeu vendu",
                platform = "PSP",
                isWishlist = false,
                saleStatus = SaleStatus.SOLD.name,
                purchasePrice = 20.0,
                estimatedValue = 90.0,
                soldPrice = 85.0
            ),
            GameItem(
                id = "g4",
                title = "Jeu wishlist",
                platform = "PlayStation 5",
                isWishlist = true,
                purchasePrice = 50.0,
                estimatedValue = 60.0
            )
        )

        val combined = HardwareAnalyticsUtil.computeCombinedWealth(games, sampleHardware)

        // Active games only: g1 (100/250) + g2 (40/70) => invested=140, estimated=320
        assertEquals(140.0, combined.gamesInvested, 0.01)
        assertEquals(320.0, combined.gamesEstimatedValue, 0.01)

        // Hardware: invested=659.99, estimated=815.0
        assertEquals(659.99, combined.hardwareInvested, 0.01)
        assertEquals(815.0, combined.hardwareEstimatedValue, 0.01)

        // Global combined: invested=799.99, estimated=1135.0, netGain=335.01
        assertEquals(799.99, combined.globalInvested, 0.01)
        assertEquals(1135.0, combined.globalEstimatedValue, 0.01)
        assertEquals(335.01, combined.globalNetGain, 0.01)
    }

    @Test
    fun pdfInsuranceDossier_includesOrExcludesHardwareBasedOnOption() {
        val games = listOf(
            GameItem(
                id = "g1",
                title = "Zelda: Tears of the Kingdom",
                platform = "Nintendo Switch",
                isWishlist = false,
                purchasePrice = 55.0,
                estimatedValue = 65.0
            )
        )

        val withoutHardware = PdfInsuranceExportUtil.prepareInsuranceDossier(
            allGames = games,
            selectedPlatform = "Toutes",
            hardwareItems = sampleHardware,
            includeHardware = false
        )
        assertTrue(withoutHardware.hardwareItems.isEmpty())
        assertEquals(0.0, withoutHardware.hardwareEstimatedValue, 0.01)
        assertEquals(65.0, withoutHardware.globalEstimatedValue, 0.01)

        val withHardware = PdfInsuranceExportUtil.prepareInsuranceDossier(
            allGames = games,
            selectedPlatform = "Toutes",
            hardwareItems = sampleHardware,
            includeHardware = true
        )
        assertEquals(4, withHardware.hardwareItems.size)
        assertEquals(815.0, withHardware.hardwareEstimatedValue, 0.01)
        assertEquals(880.0, withHardware.globalEstimatedValue, 0.01)
        assertEquals(714.99, withHardware.globalInvested, 0.01)

        val filteredByPlatform = PdfInsuranceExportUtil.prepareInsuranceDossier(
            allGames = games,
            selectedPlatform = "Nintendo Switch",
            hardwareItems = sampleHardware,
            includeHardware = true
        )
        assertEquals(1, filteredByPlatform.games.size)
        assertEquals(1, filteredByPlatform.hardwareItems.size)
        assertEquals("hw4", filteredByPlatform.hardwareItems.first().id)
        assertFalse(filteredByPlatform.hardwareItems.any { it.platform == "PSP" })
    }
}
