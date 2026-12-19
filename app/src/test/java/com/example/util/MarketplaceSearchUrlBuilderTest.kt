package com.example.util

import com.example.data.model.GameItem
import com.example.data.model.withPriceAlert
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarketplaceSearchUrlBuilderTest {

    @Test
    fun buildVintedUrl_matchesExactFormatWithMaxPrice() {
        val url = MarketplaceSearchUrlBuilder.buildVintedUrl(
            title = "Aladdin",
            console = "Sega Game Gear",
            maxPrice = 20.0,
            completeness = "Loose"
        )
        assertEquals(
            "https://www.vinted.fr/catalog?search_text=Aladdin%20Sega%20Game%20Gear&price_to=20&order=newest_first",
            url
        )
    }

    @Test
    fun buildEbayUrl_matchesExactFormatWithAndWithoutEuFilter() {
        val urlWithEu = MarketplaceSearchUrlBuilder.buildEbayUrl(
            title = "Aladdin",
            console = "Sega Game Gear",
            maxPrice = 20.0,
            completeness = "Loose",
            preferEuLocation = true
        )
        assertEquals(
            "https://www.ebay.fr/sch/i.html?_nkw=Aladdin%20Sega%20Game%20Gear&_udhi=20&_sop=10&LH_PrefLoc=1",
            urlWithEu
        )

        val urlWithoutEu = MarketplaceSearchUrlBuilder.buildEbayUrl(
            title = "Aladdin",
            console = "Sega Game Gear",
            maxPrice = 20.0,
            completeness = "Loose",
            preferEuLocation = false
        )
        assertEquals(
            "https://www.ebay.fr/sch/i.html?_nkw=Aladdin%20Sega%20Game%20Gear&_udhi=20&_sop=10",
            urlWithoutEu
        )
    }

    @Test
    fun buildUrls_omitsPriceFilterWhenMaxPriceNotSet() {
        val vinted = MarketplaceSearchUrlBuilder.buildVintedUrl(
            title = "Chrono Trigger",
            console = "Super Nintendo",
            maxPrice = 0.0,
            completeness = "Loose"
        )
        assertFalse(vinted.contains("price_to="))
        assertTrue(vinted.endsWith("&order=newest_first"))

        val ebay = MarketplaceSearchUrlBuilder.buildEbayUrl(
            title = "Chrono Trigger",
            console = "Super Nintendo",
            maxPrice = -5.0,
            completeness = "Loose"
        )
        assertFalse(ebay.contains("_udhi="))
        assertTrue(ebay.contains("_sop=10"))
    }

    @Test
    fun buildSearchQuery_appendsCompletForCibAndEncodesAccents() {
        val query = MarketplaceSearchUrlBuilder.buildSearchQuery(
            title = "Pokémon Émeraude",
            console = "Game Boy Advance",
            completeness = "CIB"
        )
        assertEquals("Pokémon Émeraude Game Boy Advance complet", query)

        val vintedUrl = MarketplaceSearchUrlBuilder.buildVintedUrl(
            title = "Pokémon Émeraude",
            console = "Game Boy Advance",
            maxPrice = 85.5,
            completeness = "CIB"
        )
        assertTrue(vintedUrl.contains("price_to=85.5"))
        assertTrue(vintedUrl.contains("%20complet"))
        assertTrue(vintedUrl.contains("Pok%C3%A9mon"))
    }

    @Test
    fun gameItemExtensions_useStoredMaxTargetPrice() {
        val game = GameItem(
            title = "Aladdin",
            platform = "Sega Game Gear",
            completeness = "Loose",
            isWishlist = true
        ).withPriceAlert(maxTargetPrice = 25.0, isEnabled = false)

        assertEquals(
            "https://www.vinted.fr/catalog?search_text=Aladdin%20Sega%20Game%20Gear&price_to=25&order=newest_first",
            game.buildVintedSearchUrl()
        )
        assertEquals(
            "https://www.ebay.fr/sch/i.html?_nkw=Aladdin%20Sega%20Game%20Gear&_udhi=25&_sop=10&LH_PrefLoc=1",
            game.buildEbaySearchUrl()
        )
        assertEquals(
            "https://www.leboncoin.fr/recherche?category=43&text=Aladdin%20Sega%20Game%20Gear&sort=time&order=desc&price=min-25",
            game.buildLeboncoinSearchUrl()
        )
        assertEquals(
            "https://www.ebay.fr/sch/i.html?_nkw=Aladdin%20Sega%20Game%20Gear&LH_Sold=1&LH_Complete=1&_sop=13",
            game.buildEbaySoldListingsUrl()
        )
    }

    @Test
    fun buildLeboncoinSearchUrl_formatsCategorySortingCibAndRoundedPrice() {
        val urlWithPrice = MarketplaceSearchUrlBuilder.buildLeboncoinSearchUrl(
            title = "Pokémon Émeraude",
            console = "Game Boy Advance",
            maxPrice = 84.6,
            completeness = "CIB"
        )
        assertEquals(
            "https://www.leboncoin.fr/recherche?category=43&text=Pok%C3%A9mon%20%C3%89meraude%20Game%20Boy%20Advance%20complet&sort=time&order=desc&price=min-85",
            urlWithPrice
        )

        val urlWithoutPrice = MarketplaceSearchUrlBuilder.buildLeboncoinSearchUrl(
            title = "Chrono Trigger",
            console = "Super Nintendo",
            maxPrice = 0.0,
            completeness = "Loose"
        )
        assertEquals(
            "https://www.leboncoin.fr/recherche?category=43&text=Chrono%20Trigger%20Super%20Nintendo&sort=time&order=desc",
            urlWithoutPrice
        )
        assertFalse(urlWithoutPrice.contains("price="))
    }

    @Test
    fun buildEbaySoldListingsUrl_includesSoldCompleteAndRecentSortFlags() {
        val url = MarketplaceSearchUrlBuilder.buildEbaySoldListingsUrl(
            title = "The Legend of Zelda: Ocarina of Time",
            console = "Nintendo 64",
            completeness = "CIB"
        )
        assertTrue(url.startsWith("https://www.ebay.fr/sch/i.html?_nkw="))
        assertTrue(url.contains("%20complet"))
        assertTrue(url.contains("&LH_Sold=1"))
        assertTrue(url.contains("&LH_Complete=1"))
        assertTrue(url.endsWith("&_sop=13"))
    }

    @Test
    fun formatCompactEuro_formatsIntegersAndDecimalsCleanly() {
        assertEquals("20 €", MarketplaceSearchUrlBuilder.formatCompactEuro(20.0))
        assertEquals("24,50 €", MarketplaceSearchUrlBuilder.formatCompactEuro(24.5))
        assertEquals("", MarketplaceSearchUrlBuilder.formatCompactEuro(0.0))
    }
}
