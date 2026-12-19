package com.example.ai

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class BarcodeOnlineLookupServiceTest {

    @Test
    fun buildBarcodeVariants_generatesUpcAVariantForLeadingZeroEan13() {
        val variants = BarcodeOnlineLookupService.buildBarcodeVariants("0045496-590741")
        assertEquals(listOf("0045496590741", "045496590741"), variants)
    }

    @Test
    fun buildBarcodeVariants_generatesEan13VariantFor12DigitUpcA() {
        val variants = BarcodeOnlineLookupService.buildBarcodeVariants("045496 590741")
        assertEquals(listOf("045496590741", "0045496590741"), variants)
    }

    @Test
    fun buildBarcodeVariants_keepsSingleVariantForEuropeanEan13() {
        val variants = BarcodeOnlineLookupService.buildBarcodeVariants("3307216245124")
        assertEquals(listOf("3307216245124"), variants)
    }

    @Test
    fun buildBarcodeVariants_returnsEmptyForBlankOrNonNumericInput() {
        assertTrue(BarcodeOnlineLookupService.buildBarcodeVariants("   ---  ").isEmpty())
    }

    @Test
    fun parseUpcItemDbResponse_extractsAndCleansTitlePlatformBrandAndImage() {
        val json = """
            {
              "code": "OK",
              "total": 1,
              "offset": 0,
              "items": [
                {
                  "ean": "0045496420604",
                  "title": "Super Mario Odyssey - Nintendo Switch (PAL) - \u00c9dition Standard - PEGI 7",
                  "brand": "Nintendo",
                  "category": "Electronics > Video Game Software",
                  "images": [
                    "https:\/\/images.example.com\/mario_odyssey.jpg"
                  ]
                }
              ]
            }
        """.trimIndent()

        val product = BarcodeOnlineLookupService.parseUpcItemDbResponse(json)
        assertTrue(product != null)
        assertEquals("Super Mario Odyssey", product!!.cleanTitle)
        assertEquals("Nintendo Switch", product.detectedPlatform)
        assertEquals("Nintendo", product.brand)
        assertEquals("https://images.example.com/mario_odyssey.jpg", product.imageUrl)
    }

    @Test
    fun cleanProductTitle_stripsCommercialClutterAndDetectsPlayStationPlatform() {
        val cleaned = BarcodeOnlineLookupService.cleanProductTitle(
            "Final Fantasy VII Remake [PS4] (Version Française) - Day One Edition - Neuf sous blister"
        )
        assertEquals("Final Fantasy VII Remake", cleaned.title)
        assertEquals("PlayStation 4", cleaned.detectedPlatform)
    }

    @Test
    fun parseUpcItemDbResponse_returnsNullOnEmptyItemsOrMalformedJson() {
        assertNull(BarcodeOnlineLookupService.parseUpcItemDbResponse("""{"code":"OK","total":0,"items":[]}"""))
        assertNull(BarcodeOnlineLookupService.parseUpcItemDbResponse(""))
        assertNull(BarcodeOnlineLookupService.parseUpcItemDbResponse("not valid json"))
    }

    @Test
    fun lookupByBarcode_stepA_resolvesViaUpcAVariantOnPriceCharting() = runTest {
        val detailHtml = """
            <html>
              <head>
                <meta property="og:image" content="https://storage.googleapis.com/images.pricecharting.com/odyssey/240.jpg" />
              </head>
              <body>
                <h1 id="product_name">Super Mario Odyssey <a href="/console/nintendo-switch">Nintendo Switch</a></h1>
                <td id="used_price"><span class="price">$30.00</span></td>
                <td id="cib_price"><span class="price">$40.00</span></td>
                <td id="new_price"><span class="price">$55.00</span></td>
              </body>
            </html>
        """.trimIndent()

        val result = BarcodeOnlineLookupService.lookupByBarcodeInternal(
            rawBarcode = "0045496590741",
            priceChartingFetcher = { url ->
                if (url.contains("q=045496590741")) {
                    BarcodeHttpOutcome.Success(
                        finalUrl = "https://www.pricecharting.com/game/nintendo-switch/super-mario-odyssey",
                        body = detailHtml
                    )
                } else {
                    BarcodeHttpOutcome.Success(url, "<html><body>No results</body></html>")
                }
            },
            upcItemDbFetcher = { error("UPCitemdb should not be called when PriceCharting succeeds") },
            gameEnricher = { _, _ -> Result.failure(IllegalStateException("Unused")) },
            wikiEnricher = { _, _ -> null }
        )

        assertTrue(result is BarcodeOnlineResult.Found)
        val found = result as BarcodeOnlineResult.Found
        assertEquals("0045496590741", found.barcode)
        assertEquals("Super Mario Odyssey", found.game.title)
        assertEquals("Nintendo Switch", found.game.platform)
        assertEquals("0045496590741", found.game.barcode)
        assertEquals("https://storage.googleapis.com/images.pricecharting.com/odyssey/240.jpg", found.game.coverUrl)
        assertEquals(36.8, found.game.estimatedValue, 0.01)
        assertEquals(27.6, found.priceLooseEur!!, 0.01)
        assertEquals(36.8, found.priceCibEur!!, 0.01)
        assertEquals(50.6, found.priceNewEur!!, 0.01)
    }

    @Test
    fun lookupByBarcode_stepB_fallsBackToUpcItemDbAndEnrichesWithGameScraper() = runTest {
        val upcJson = """
            {
              "code": "OK",
              "total": 1,
              "items": [
                {
                  "title": "The Legend of Zelda: Breath of the Wild - Nintendo Switch (PAL)",
                  "brand": "Nintendo",
                  "images": ["https://images.example.com/botw_upc.jpg"]
                }
              ]
            }
        """.trimIndent()

        var capturedTitle = ""
        var capturedPlatform: String? = null

        val result = BarcodeOnlineLookupService.lookupByBarcodeInternal(
            rawBarcode = "0045496420246",
            priceChartingFetcher = { url -> BarcodeHttpOutcome.Success(url, "<html><body>Empty</body></html>") },
            upcItemDbFetcher = { url -> BarcodeHttpOutcome.Success(url, upcJson) },
            gameEnricher = { title, platformHint ->
                capturedTitle = title
                capturedPlatform = platformHint
                Result.success(
                    ScrapedGameData(
                        title = "The Legend of Zelda: Breath of the Wild",
                        platform = "Nintendo Switch",
                        publisher = "Nintendo",
                        releaseYear = 2017,
                        coverUrl = "https://upload.wikimedia.org/botw.jpg",
                        genre = "Action-Aventure",
                        format = "Cartouche",
                        estimatedValue = 41.40,
                        source = "Wikipédia & PriceCharting.com",
                        priceLooseEur = 32.20,
                        priceCibEur = 41.40,
                        priceNewEur = 55.20
                    )
                )
            },
            wikiEnricher = { _, _ -> null }
        )

        assertEquals("The Legend of Zelda: Breath of the Wild", capturedTitle)
        assertEquals("Nintendo Switch", capturedPlatform)
        assertTrue(result is BarcodeOnlineResult.Found)
        val found = result as BarcodeOnlineResult.Found
        assertEquals("The Legend of Zelda: Breath of the Wild", found.game.title)
        assertEquals("Nintendo Switch", found.game.platform)
        assertEquals("Nintendo", found.game.publisher)
        assertEquals(2017, found.game.releaseYear)
        assertEquals("0045496420246", found.game.barcode)
        assertEquals("https://upload.wikimedia.org/botw.jpg", found.game.coverUrl)
        assertEquals(41.40, found.game.estimatedValue, 0.01)
        assertTrue(found.source.contains("UPCitemdb"))
    }

    @Test
    fun lookupByBarcode_returnsNotFoundOnline_whenPriceChartingEmptyAndUpcRateLimited429() = runTest {
        val result = BarcodeOnlineLookupService.lookupByBarcodeInternal(
            rawBarcode = "3307216245124",
            priceChartingFetcher = { url -> BarcodeHttpOutcome.Success(url, "<html><body>No match</body></html>") },
            upcItemDbFetcher = { BarcodeHttpOutcome.HttpError(429) },
            gameEnricher = { _, _ -> Result.failure(NoSuchElementException()) },
            wikiEnricher = { _, _ -> null }
        )

        assertTrue(result is BarcodeOnlineResult.NotFoundOnline)
        assertEquals("3307216245124", result.barcode)
    }

    @Test
    fun lookupByBarcode_returnsOffline_whenAllNetworkRequestsFailWithIOException() = runTest {
        val result = BarcodeOnlineLookupService.lookupByBarcodeInternal(
            rawBarcode = "3307216245124",
            priceChartingFetcher = { BarcodeHttpOutcome.NetworkError(IOException("Unable to resolve host")) },
            upcItemDbFetcher = { BarcodeHttpOutcome.NetworkError(IOException("No network")) },
            gameEnricher = { _, _ -> Result.failure(IOException("Offline")) },
            wikiEnricher = { _, _ -> null }
        )

        assertTrue(result is BarcodeOnlineResult.Offline)
        assertEquals("3307216245124", result.barcode)
    }
}
