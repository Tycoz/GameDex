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
    }

    @Test
    fun formatCompactEuro_formatsIntegersAndDecimalsCleanly() {
        assertEquals("20 €", MarketplaceSearchUrlBuilder.formatCompactEuro(20.0))
        assertEquals("24,50 €", MarketplaceSearchUrlBuilder.formatCompactEuro(24.5))
        assertEquals("", MarketplaceSearchUrlBuilder.formatCompactEuro(0.0))
    }
}
