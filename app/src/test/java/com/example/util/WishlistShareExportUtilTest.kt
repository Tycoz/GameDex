package com.example.util

import com.example.data.model.EditionType
import com.example.data.model.GameItem
import com.example.data.model.withPriceAlert
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class WishlistShareExportUtilTest {

    private fun wishlistGame(
        id: String,
        title: String,
        platform: String,
        completeness: String = "CIB",
        estimatedValue: Double = 0.0,
        maxPrice: Double = 0.0,
        editionType: String = EditionType.STANDARD.name,
        publisher: String = "",
        region: String = "PAL",
        releaseYear: Int = 1998,
        isWishlist: Boolean = true
    ): GameItem {
        val base = GameItem(
            id = id,
            title = title,
            platform = platform,
            completeness = completeness,
            estimatedValue = estimatedValue,
            editionType = editionType,
            publisher = publisher,
            region = region,
            releaseYear = releaseYear,
            isWishlist = isWishlist
        )
        return if (maxPrice > 0.0) {
            base.withPriceAlert(maxTargetPrice = maxPrice, isEnabled = true)
        } else {
            base
        }
    }

    @Test
    fun groupWishlistByConsole_filtersOwnedAndSortsConsolesAndTitles() {
        val games = listOf(
            wishlistGame(id = "1", title = "Zelda: A Link to the Past", platform = "Super Nintendo"),
            wishlistGame(id = "2", title = "Chrono Trigger", platform = "Super Nintendo"),
            wishlistGame(id = "3", title = "Metroid Prime", platform = "GameCube"),
            wishlistGame(id = "4", title = "Owned Game Should Be Excluded", platform = "GameCube", isWishlist = false),
            wishlistGame(id = "5", title = "Mystery Title", platform = "   ")
        )

        val grouped = WishlistShareExportUtil.groupWishlistByConsole(games)

        assertEquals(listOf("Autre", "GameCube", "Super Nintendo"), grouped.keys.toList())
        assertEquals(listOf("Mystery Title"), grouped["Autre"]?.map { it.title })
        assertEquals(listOf("Metroid Prime"), grouped["GameCube"]?.map { it.title })
        assertEquals(
            listOf("Chrono Trigger", "Zelda: A Link to the Past"),
            grouped["Super Nintendo"]?.map { it.title }
        )
    }

    @Test
    fun escapeHtml_escapesAllReservedCharacters() {
        val raw = """<script>alert("Tom & Jerry's > 0")</script>"""
        val escaped = WishlistShareExportUtil.escapeHtml(raw)

        assertEquals(
            "&lt;script&gt;alert(&quot;Tom &amp; Jerry&#39;s &gt; 0&quot;)&lt;/script&gt;",
            escaped
        )
    }

    @Test
    fun generateStandaloneHtml_escapesUserControlledFieldsAndIncludesSearchControls() {
        val maliciousTitle = """<img src=x onerror="alert('xss')"> & "Special""""
        val maliciousPlatform = """SNES <PAL> & "EU""""
        val maliciousPublisher = """Studio <Test> & Co"""
        val games = listOf(
            wishlistGame(
                id = "xss",
                title = maliciousTitle,
                platform = maliciousPlatform,
                completeness = "Boîte & Notice <Mint>",
                publisher = maliciousPublisher,
                maxPrice = 80.0,
                estimatedValue = 120.0
            )
        )

        val html = WishlistShareExportUtil.generateStandaloneHtml(
            games = games,
            options = WishlistExportOptions(includeMaxPrices = true, includeEstimatedValues = true)
        )

        assertTrue(html.startsWith("<!DOCTYPE html>"))
        // Raw HTML tags or attribute breakout must never appear in the rendered markup
        assertFalse(html.contains("<img src=x"))
        assertFalse(html.contains("<PAL>"))
        assertFalse(html.contains("<Mint>"))
        assertFalse(html.contains("Studio <Test>"))

        // Escaped content must be present
        assertTrue(html.contains("&lt;img src=x onerror=&quot;alert(&#39;xss&#39;)&quot;&gt; &amp; &quot;Special&quot;"))
        assertTrue(html.contains("SNES &lt;PAL&gt; &amp; &quot;EU&quot;"))
        assertTrue(html.contains("Boîte &amp; Notice &lt;Mint&gt;"))

        // Built-in offline search input & console filter chips
        assertTrue(html.contains("""id="search-input""""))
        assertTrue(html.contains("""id="console-chips""""))
        assertTrue(html.contains("applyFilters"))
    }

    @Test
    fun generateFormattedText_respectsOptionalPriceInclusionAndExclusion() {
        val games = listOf(
            wishlistGame(
                id = "1",
                title = "Castlevania: Symphony of the Night",
                platform = "PlayStation",
                completeness = "CIB",
                maxPrice = 150.0,
                estimatedValue = 220.0,
                editionType = EditionType.COLLECTOR.name
            ),
            wishlistGame(
                id = "2",
                title = "Silent Hill",
                platform = "PlayStation",
                completeness = "Loose",
                maxPrice = 60.0,
                estimatedValue = 95.0
            )
        )

        val withMaxOnly = WishlistShareExportUtil.generateFormattedText(
            games = games,
            options = WishlistExportOptions(includeMaxPrices = true, includeEstimatedValues = false)
        )
        assertTrue(withMaxOnly.contains("### PlayStation (2)"))
        assertTrue(withMaxOnly.contains("Castlevania: Symphony of the Night"))
        assertTrue(withMaxOnly.contains("Collector"))
        assertTrue(withMaxOnly.contains("Prix max :"))
        assertTrue(withMaxOnly.contains("Budget max cumulé :"))
        assertFalse(withMaxOnly.contains("Cote :"))
        assertFalse(withMaxOnly.contains("Cote estimée totale :"))

        val withoutAnyPrice = WishlistShareExportUtil.generateFormattedText(
            games = games,
            options = WishlistExportOptions(includeMaxPrices = false, includeEstimatedValues = false)
        )
        assertTrue(withoutAnyPrice.contains("- **Castlevania: Symphony of the Night** — CIB • Collector"))
        assertFalse(withoutAnyPrice.contains("Prix max :"))
        assertFalse(withoutAnyPrice.contains("Budget max cumulé :"))
        assertFalse(withoutAnyPrice.contains("Cote :"))

        val withBothPrices = WishlistShareExportUtil.generateFormattedText(
            games = games,
            options = WishlistExportOptions(includeMaxPrices = true, includeEstimatedValues = true)
        )
        assertTrue(withBothPrices.contains("Prix max :"))
        assertTrue(withBothPrices.contains("Cote :"))
        assertTrue(withBothPrices.contains("Budget max cumulé :"))
        assertTrue(withBothPrices.contains("Cote estimée totale :"))
    }

    @Test
    fun generateStandaloneHtml_respectsOptionalPriceToggles() {
        val games = listOf(
            wishlistGame(
                id = "1",
                title = "Paper Mario",
                platform = "Nintendo 64",
                completeness = "CIB",
                maxPrice = 90.0,
                estimatedValue = 140.0
            )
        )

        val htmlNoPrices = WishlistShareExportUtil.generateStandaloneHtml(
            games = games,
            options = WishlistExportOptions(includeMaxPrices = false, includeEstimatedValues = false)
        )
        assertFalse(htmlNoPrices.contains("""class="price-max""""))
        assertFalse(htmlNoPrices.contains("""class="price-est""""))
        assertFalse(htmlNoPrices.contains("Max :"))
        assertFalse(htmlNoPrices.contains("Cote :"))
        assertFalse(htmlNoPrices.contains("Budget max cumulé"))
        assertFalse(htmlNoPrices.contains("Cote estimée totale"))

        val htmlWithBoth = WishlistShareExportUtil.generateStandaloneHtml(
            games = games,
            options = WishlistExportOptions(includeMaxPrices = true, includeEstimatedValues = true)
        )
        assertTrue(htmlWithBoth.contains("""class="price-max""""))
        assertTrue(htmlWithBoth.contains("""class="price-est""""))
        assertTrue(htmlWithBoth.contains("Budget max cumulé"))
        assertTrue(htmlWithBoth.contains("Cote estimée totale"))
    }

    @Test
    fun generateHtmlFileName_formatsDatePatternAccurately() {
        val calendar = Calendar.getInstance(TimeZone.getDefault()).apply {
            set(2026, Calendar.MAY, 9, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val fileName = WishlistShareExportUtil.generateHtmlFileName(calendar.timeInMillis)
        assertEquals("GameDex_Wishlist_2026-05-09.html", fileName)
    }

    @Test
    fun emptyWishlist_handlesGracefullyForTextAndHtml() {
        val ownedOnly = listOf(
            wishlistGame(id = "owned", title = "Tetris", platform = "Game Boy", isWishlist = false)
        )

        val text = WishlistShareExportUtil.generateFormattedText(ownedOnly)
        val html = WishlistShareExportUtil.generateStandaloneHtml(ownedOnly)

        assertTrue(text.contains("vide"))
        assertTrue(html.contains("Votre Wishlist est actuellement vide."))
    }
}
