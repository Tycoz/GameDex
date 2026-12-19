package com.example.ai

import android.util.Log
import com.example.data.model.ConsoleCatalog
import com.example.data.model.GameItem
import com.example.data.network.NetworkClient
import com.example.util.BarcodeLookupUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Result of an online EAN/UPC barcode resolution cascade.
 */
sealed interface BarcodeOnlineResult {
    val barcode: String

    data class Found(
        override val barcode: String,
        val game: GameItem,
        val source: String,
        val priceLooseEur: Double? = null,
        val priceCibEur: Double? = null,
        val priceNewEur: Double? = null,
        val priceChartingUrl: String? = null
    ) : BarcodeOnlineResult

    data class NotFoundOnline(
        override val barcode: String
    ) : BarcodeOnlineResult

    data class Offline(
        override val barcode: String
    ) : BarcodeOnlineResult
}

/**
 * Parsed product metadata from a UPCitemdb trial lookup JSON payload.
 */
data class UpcItemDbProduct(
    val rawTitle: String,
    val cleanTitle: String,
    val detectedPlatform: String? = null,
    val brand: String? = null,
    val imageUrl: String = ""
)

/**
 * Result of cleaning a retail product title into a canonical game title + optional platform hint.
 */
data class CleanedProductTitle(
    val title: String,
    val detectedPlatform: String?
)

/**
 * Low-level HTTP fetch outcome used internally (and injectable for pure JVM unit testing).
 */
internal sealed interface BarcodeHttpOutcome {
    data class Success(val finalUrl: String, val body: String) : BarcodeHttpOutcome
    data class HttpError(val code: Int) : BarcodeHttpOutcome
    data class NetworkError(val exception: IOException) : BarcodeHttpOutcome
}

/**
 * Online barcode resolution service for GameDex using OkHttp + Coroutines on Dispatchers.IO.
 *
 * Cascade strategy:
 * - Step A: Direct barcode query on PriceCharting.com (with EAN-13 / UPC-A 12-digit fallback).
 * - Step B: Fallback to public UPCitemdb trial endpoint (5s timeout, silent 429/HTTP error handling),
 *   cleaning the commercial title and enriching metadata + cover + valuation via [GameScraperService].
 * - Step C: Explicit [BarcodeOnlineResult.NotFoundOnline] (or [BarcodeOnlineResult.Offline] on network
 *   unavailability) so the UI can guide the user to Photo / AI cover scanning or manual entry.
 */
object BarcodeOnlineLookupService {

    private const val TAG = "BarcodeOnlineLookup"
    private const val UPC_ITEM_DB_ENDPOINT = "https://api.upcitemdb.com/prod/trial/lookup?upc="
    private const val BROWSER_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Mobile; rv:124.0) Gecko/124.0 Firefox/124.0"

    private val priceChartingClient by lazy {
        NetworkClient.baseClient.newBuilder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val upcItemDbClient by lazy {
        NetworkClient.baseClient.newBuilder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .callTimeout(5, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    /**
     * Ordered platform aliases (longest / most specific first so "Nintendo Switch 2" matches
     * before "Nintendo Switch", "PlayStation 5" before "PlayStation", "Wii U" before "Wii", etc.).
     */
    private val PLATFORM_TOKEN_MAPPINGS: List<Pair<Regex, String>> = listOf(
        Regex("\\b(?:nintendo\\s+)?switch\\s*2\\b", RegexOption.IGNORE_CASE) to "Nintendo Switch 2",
        Regex("\\b(?:nintendo\\s+)?switch\\b|\\bnsw\\b", RegexOption.IGNORE_CASE) to "Nintendo Switch",
        Regex("\\bplaystation\\s*5\\b|\\bps\\s*5\\b", RegexOption.IGNORE_CASE) to "PlayStation 5",
        Regex("\\bplaystation\\s*4\\b|\\bps\\s*4\\b", RegexOption.IGNORE_CASE) to "PlayStation 4",
        Regex("\\bplaystation\\s*3\\b|\\bps\\s*3\\b", RegexOption.IGNORE_CASE) to "PlayStation 3",
        Regex("\\bplaystation\\s*2\\b|\\bps\\s*2\\b", RegexOption.IGNORE_CASE) to "PlayStation 2",
        Regex("\\bplaystation\\s*vita\\b|\\bps\\s*vita\\b|\\bvita\\b", RegexOption.IGNORE_CASE) to "PlayStation Vita",
        Regex("\\bplaystation\\s*portable\\b|\\bpsp\\b", RegexOption.IGNORE_CASE) to "PSP",
        Regex("\\bplaystation\\s*1\\b|\\bps\\s*1\\b|\\bpsx\\b|\\bplaystation\\b", RegexOption.IGNORE_CASE) to "PlayStation",
        Regex("\\bxbox\\s+series\\s*x(?:\\s*/\\s*s)?\\b|\\bxbox\\s+series\\s*s\\b|\\bxsx\\b", RegexOption.IGNORE_CASE) to "Xbox Series X/S",
        Regex("\\bxbox\\s+one\\b|\\bxbone\\b", RegexOption.IGNORE_CASE) to "Xbox One",
        Regex("\\bxbox\\s+360\\b|\\bx360\\b", RegexOption.IGNORE_CASE) to "Xbox 360",
        Regex("\\bxbox\\b", RegexOption.IGNORE_CASE) to "Xbox",
        Regex("\\bnew\\s+nintendo\\s+3ds\\b|\\bnintendo\\s+3ds\\b|\\b3ds\\b", RegexOption.IGNORE_CASE) to "Nintendo 3DS",
        Regex("\\bnintendo\\s+ds\\b|\\bnds\\b", RegexOption.IGNORE_CASE) to "Nintendo DS",
        Regex("\\bgame\\s*boy\\s+advance\\b|\\bgba\\b", RegexOption.IGNORE_CASE) to "Game Boy Advance",
        Regex("\\bgame\\s*boy\\s+color\\b|\\bgbc\\b", RegexOption.IGNORE_CASE) to "Game Boy Color",
        Regex("\\bgame\\s*boy\\b", RegexOption.IGNORE_CASE) to "Game Boy",
        Regex("\\bnintendo\\s+64\\b|\\bn64\\b", RegexOption.IGNORE_CASE) to "Nintendo 64",
        Regex("\\bsuper\\s+nintendo(?:\\s+entertainment\\s+system)?\\b|\\bsuper\\s+famicom\\b|\\bsnes\\b", RegexOption.IGNORE_CASE) to "Super Nintendo",
        Regex("\\bnintendo\\s+entertainment\\s+system\\b|\\bfamicom\\b|\\bnes\\b", RegexOption.IGNORE_CASE) to "NES",
        Regex("\\b(?:nintendo\\s+)?game\\s*cube\\b|\\bgcn\\b", RegexOption.IGNORE_CASE) to "GameCube",
        Regex("\\b(?:nintendo\\s+)?wii\\s*u\\b", RegexOption.IGNORE_CASE) to "Wii U",
        Regex("\\b(?:nintendo\\s+)?wii\\b", RegexOption.IGNORE_CASE) to "Wii",
        Regex("\\b(?:sega\\s+)?dreamcast\\b", RegexOption.IGNORE_CASE) to "Dreamcast",
        Regex("\\b(?:sega\\s+)?saturn\\b", RegexOption.IGNORE_CASE) to "Sega Saturn",
        Regex("\\b(?:sega\\s+)?mega\\s*drive\\b|\\b(?:sega\\s+)?genesis\\b", RegexOption.IGNORE_CASE) to "Mega Drive",
        Regex("\\b(?:sega\\s+)?master\\s+system\\b", RegexOption.IGNORE_CASE) to "Master System",
        Regex("\\b(?:sega\\s+)?game\\s*gear\\b", RegexOption.IGNORE_CASE) to "Game Gear",
        Regex("\\bneo\\s*geo\\b", RegexOption.IGNORE_CASE) to "Neo Geo",
        Regex("\\bpc\\s+engine\\b|\\bturbografx\\b", RegexOption.IGNORE_CASE) to "PC Engine"
    )

    private val COMMERCIAL_NOISE_PATTERNS: List<Regex> = listOf(
        // Bracketed or parenthesized retail/region/rating qualifiers
        Regex("\\[(?:[^\\]]*(?:pal|ntsc|fr|vf|eu|uk|us|jp|pegi|import|[eéÉ]dition|standard|limit[eéÉ]e|limited|collector|day\\s*one|switch|ps[1-5]|xbox|wii|3ds|nds|gba|n64|snes|nes|gamecube|neuf|occasion|code)[^\\]]*)\\]", RegexOption.IGNORE_CASE),
        Regex("\\((?:[^)]*(?:pal|ntsc|fr|vf|eu|uk|us|jp|pegi|import|[eéÉ]dition|standard|limit[eéÉ]e|limited|collector|day\\s*one|switch|ps[1-5]|xbox|wii|3ds|nds|gba|n64|snes|nes|gamecube|neuf|occasion|version\\s+fran[cçÇ]aise|code\\s+de\\s+t[eéÉ]l[eéÉ]chargement|jeu\\s+vid[eéÉ]o|video\\s+game)[^)]*)\\)", RegexOption.IGNORE_CASE),
        // Standalone commercial / retail marketing mentions (Unicode-aware boundaries)
        Regex("(?<![\\p{L}\\p{N}])(?:[eéÉ]dition\\s+standard|standard\\s+edition|day\\s+one\\s+edition|[eéÉ]dition\\s+day\\s+one|[eéÉ]dition\\s+limit[eéÉ]e|limited\\s+edition|[eéÉ]dition\\s+collector|collector'?s?\\s+edition|nintendo\\s+selects|playstation\\s+hits|greatest\\s+hits|platinum\\s+hits|classics\\s+edition)(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE),
        Regex("(?<![\\p{L}\\p{N}])(?:version\\s+fran[cçÇ]aise|bo[iîÎ]te\\s+et\\s+jeu\\s+en\\s+fran[cçÇ]ais|jeu\\s+vid[eéÉ]o|video\\s+game|neuf\\s+sous\\s+blister|sous\\s+blister|code\\s+de\\s+t[eéÉ]l[eéÉ]chargement|download\\s+code|import\\s+(?:uk|jp|us|eu)|pegi\\s*\\d{1,2}\\+?)(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE),
        Regex("(?<![\\p{L}\\p{N}])(?:jeu\\s+(?:nintendo\\s+)?(?:switch|ps[1-5]|playstation\\s*[1-5]?|xbox(?:\\s+one|\\s+series\\s*x|360)?|wii\\s*u?|3ds|ds))(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE),
        Regex("(?<![\\p{L}\\p{N}])(?:pal|ntsc-u|ntsc-j|ntsc|fr|vf|cib|loose)(?![\\p{L}\\p{N}])$", RegexOption.IGNORE_CASE)
    )

    private val REGION_PREFIX_REGEX = Regex("^(PAL|JP|NTSC-J|NTSC-U|NTSC|EU|Asian)\\s+", RegexOption.IGNORE_CASE)
    private val MULTI_SPACE_REGEX = Regex("\\s{2,}")
    private val TRAILING_SEPARATORS_REGEX = Regex("(?:\\s*[\\-|/:;,•]+\\s*)+$")
    private val LEADING_SEPARATORS_REGEX = Regex("^(?:\\s*[\\-|/:;,•]+\\s*)+")

    /**
     * Generates the ordered list of barcode variants to query online.
     * - Normalizes digits only (strips spaces/hyphens).
     * - For a 13-digit EAN-13 starting with '0', also returns the 12-digit UPC-A variant.
     * - For a 12-digit UPC-A, also returns the 13-digit leading-'0' EAN-13 variant.
     */
    fun buildBarcodeVariants(rawBarcode: String): List<String> {
        val normalized = BarcodeLookupUtil.normalize(rawBarcode)
        if (normalized.isEmpty()) return emptyList()

        return when {
            normalized.length == 13 && normalized.startsWith('0') -> {
                listOf(normalized, normalized.substring(1))
            }
            normalized.length == 12 -> {
                listOf(normalized, "0$normalized")
            }
            else -> listOf(normalized)
        }
    }

    /**
     * Cleans a raw retail product title (e.g. from UPCitemdb) by extracting any embedded console
     * name and stripping commercial/edition/region clutter.
     */
    fun cleanProductTitle(rawTitle: String): CleanedProductTitle {
        val trimmed = rawTitle.trim()
        if (trimmed.isEmpty()) return CleanedProductTitle("", null)

        // 1. Detect platform before stripping platform tokens
        var detectedPlatform: String? = null
        for ((pattern, canonicalName) in PLATFORM_TOKEN_MAPPINGS) {
            if (pattern.containsMatchIn(trimmed)) {
                detectedPlatform = canonicalName
                break
            }
        }

        // 2. Strip commercial noise patterns
        var cleaned = trimmed
        for (noise in COMMERCIAL_NOISE_PATTERNS) {
            cleaned = noise.replace(cleaned, " ")
        }

        // 3. Strip platform tokens (e.g. "- Nintendo Switch", "(PS5)", "Xbox One / Xbox Series X")
        for ((pattern, _) in PLATFORM_TOKEN_MAPPINGS) {
            cleaned = pattern.replace(cleaned, " ")
        }

        // 4. Clean empty parentheses/brackets, dangling connectors ("pour", "for", "-", "|", "/")
        cleaned = cleaned
            .replace(Regex("\\(\\s*\\)|\\[\\s*]"), " ")
            .replace(Regex("\\s+(?:pour|for|sur|on)\\s*$", RegexOption.IGNORE_CASE), "")
            .replace(Regex("(?:\\s*[\\-|/|•]+\\s*){2,}"), " ")
            .replace(MULTI_SPACE_REGEX, " ")
            .replace(LEADING_SEPARATORS_REGEX, "")
            .replace(TRAILING_SEPARATORS_REGEX, "")
            .trim()

        // Safety fallback if over-stripped
        val finalTitle = cleaned.ifBlank { trimmed }
        return CleanedProductTitle(
            title = finalTitle,
            detectedPlatform = detectedPlatform
        )
    }

    /**
     * Normalizes a raw platform/console name (e.g. "PAL Nintendo Switch", "Playstation 4", "JP Super Famicom")
     * onto GameDex's canonical [ConsoleCatalog] name.
     */
    fun normalizePlatformName(rawPlatform: String?): String {
        val raw = rawPlatform?.trim().orEmpty()
        if (raw.isEmpty()) return "Autre"

        val withoutRegion = REGION_PREFIX_REGEX.replace(raw, "").trim()
        for ((pattern, canonicalName) in PLATFORM_TOKEN_MAPPINGS) {
            if (pattern.containsMatchIn(withoutRegion)) {
                return canonicalName
            }
        }

        val catalogMatch = ConsoleCatalog.findByName(withoutRegion)
        return catalogMatch?.name ?: withoutRegion.ifBlank { "Autre" }
    }

    /**
     * Deduces the likely game region from PriceCharting console prefix or EAN/UPC country prefix.
     */
    fun deduceRegion(rawConsoleName: String?, normalizedBarcode: String): String {
        val console = rawConsoleName?.trim().orEmpty()
        return when {
            console.startsWith("JP ", ignoreCase = true) || console.contains("NTSC-J", ignoreCase = true) -> "NTSC-J"
            console.startsWith("PAL ", ignoreCase = true) -> "PAL"
            normalizedBarcode.length == 12 || (normalizedBarcode.length == 13 && normalizedBarcode.startsWith('0')) -> "NTSC-U"
            normalizedBarcode.length == 13 && (normalizedBarcode.startsWith("45") || normalizedBarcode.startsWith("49")) -> "NTSC-J"
            else -> "PAL"
        }
    }

    /**
     * Parses a UPCitemdb JSON response body without relying on Android's org.json runtime
     * (so it works identically on Android and in pure JVM unit tests).
     */
    fun parseUpcItemDbResponse(jsonBody: String): UpcItemDbProduct? {
        val trimmed = jsonBody.trim()
        if (trimmed.isEmpty()) return null

        val itemsArraySlice = extractJsonArraySlice(trimmed, "items") ?: return null
        val firstItemObject = extractFirstJsonObject(itemsArraySlice) ?: return null

        val rawTitle = extractJsonStringField(firstItemObject, "title")?.trim().orEmpty()
        if (rawTitle.isEmpty()) return null

        val brand = extractJsonStringField(firstItemObject, "brand")
            ?.trim()
            ?.takeIf { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) }

        val category = extractJsonStringField(firstItemObject, "category")?.trim().orEmpty()
        val imagesSlice = extractJsonArraySlice(firstItemObject, "images")
        val firstImageUrl = imagesSlice
            ?.let { extractFirstJsonStringFromArray(it) }
            ?.let { GameScraperService.sanitizeCoverUrl(it) }
            ?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
            .orEmpty()

        val cleaned = cleanProductTitle(rawTitle)
        val platformFromCategory = if (cleaned.detectedPlatform == null && category.isNotBlank()) {
            cleanProductTitle(category).detectedPlatform
        } else {
            null
        }

        return UpcItemDbProduct(
            rawTitle = rawTitle,
            cleanTitle = cleaned.title,
            detectedPlatform = cleaned.detectedPlatform ?: platformFromCategory,
            brand = brand,
            imageUrl = firstImageUrl
        )
    }

    /**
     * Resolves an EAN/UPC barcode online using the 3-step cascade:
     * A) PriceCharting direct search -> B) UPCitemdb + GameScraperService -> C) NotFoundOnline / Offline.
     */
    suspend fun lookupByBarcode(rawBarcode: String): BarcodeOnlineResult = withContext(Dispatchers.IO) {
        lookupByBarcodeInternal(
            rawBarcode = rawBarcode,
            priceChartingFetcher = ::fetchPriceChartingUrl,
            upcItemDbFetcher = ::fetchUpcItemDbUrl,
            gameEnricher = { title, platformHint -> GameScraperService.scrapeGame(title, platformHint) },
            wikiEnricher = { title, platformHint -> GameScraperService.scrapeWikipedia(title, platformHint) }
        )
    }

    internal suspend fun lookupByBarcodeInternal(
        rawBarcode: String,
        priceChartingFetcher: (String) -> BarcodeHttpOutcome,
        upcItemDbFetcher: (String) -> BarcodeHttpOutcome,
        gameEnricher: suspend (title: String, platformHint: String?) -> Result<ScrapedGameData>,
        wikiEnricher: (title: String, platformHint: String?) -> ScrapedGameData?
    ): BarcodeOnlineResult {
        val variants = buildBarcodeVariants(rawBarcode)
        val primaryBarcode = variants.firstOrNull()
        if (primaryBarcode.isNullOrEmpty()) {
            return BarcodeOnlineResult.NotFoundOnline(rawBarcode.trim())
        }

        var networkAttemptCount = 0
        var networkErrorCount = 0

        // ==================== STEP A: Direct PriceCharting barcode search ====================
        for (variant in variants) {
            val searchUrl = PriceChartingScraper.buildBarcodeSearchUrl(variant)
            networkAttemptCount++
            when (val outcome = priceChartingFetcher(searchUrl)) {
                is BarcodeHttpOutcome.NetworkError -> {
                    networkErrorCount++
                    logWarn("PriceCharting network error for $variant: ${outcome.exception.message}")
                }
                is BarcodeHttpOutcome.HttpError -> {
                    logWarn("PriceCharting HTTP ${outcome.code} for $variant")
                }
                is BarcodeHttpOutcome.Success -> {
                    val pcMatch = parsePriceChartingBarcodePage(
                        html = outcome.body,
                        finalUrl = outcome.finalUrl,
                        searchedBarcode = variant
                    )
                    if (pcMatch != null) {
                        val normalizedPlatform = normalizePlatformName(pcMatch.consoleName)
                        val region = deduceRegion(pcMatch.consoleName, primaryBarcode)
                        val format = deduceFormat(normalizedPlatform)

                        // Optionally enrich missing cover/publisher/year via Wikipedia (never fatal)
                        val wikiInfo = runCatching {
                            wikiEnricher(pcMatch.gameTitle, normalizedPlatform)
                        }.getOrNull()

                        val finalCover = pcMatch.coverUrl.ifBlank { wikiInfo?.coverUrl.orEmpty() }
                        val finalPublisher = wikiInfo?.publisher?.takeIf { it.isNotBlank() && it != "Inconnu" }.orEmpty()
                        val finalYear = wikiInfo?.releaseYear?.takeIf { it in 1970..2035 } ?: 2000
                        val finalGenre = wikiInfo?.genre.orEmpty()
                        val sourceLabel = if (wikiInfo != null) "PriceCharting.com & Wikipédia" else "PriceCharting.com"

                        val game = GameItem(
                            title = pcMatch.gameTitle,
                            platform = normalizedPlatform,
                            publisher = finalPublisher,
                            releaseYear = finalYear,
                            genre = finalGenre,
                            format = format,
                            region = region,
                            barcode = primaryBarcode,
                            estimatedValue = pcMatch.estimatedValueEur,
                            coverUrl = finalCover,
                            notes = wikiInfo?.description.orEmpty()
                        )
                        return BarcodeOnlineResult.Found(
                            barcode = primaryBarcode,
                            game = game,
                            source = sourceLabel,
                            priceLooseEur = pcMatch.loosePriceEur,
                            priceCibEur = pcMatch.cibPriceEur,
                            priceNewEur = pcMatch.newPriceEur,
                            priceChartingUrl = pcMatch.productUrl
                        )
                    }
                }
            }
        }

        // ==================== STEP B: Public UPCitemdb trial fallback ====================
        for (variant in variants) {
            val url = "$UPC_ITEM_DB_ENDPOINT${URLEncoder.encode(variant, "UTF-8")}"
            networkAttemptCount++
            when (val outcome = upcItemDbFetcher(url)) {
                is BarcodeHttpOutcome.NetworkError -> {
                    networkErrorCount++
                    logWarn("UPCitemdb network error for $variant: ${outcome.exception.message}")
                }
                is BarcodeHttpOutcome.HttpError -> {
                    // Handle 429 rate-limit / 404 / 5xx silently
                    logWarn("UPCitemdb HTTP ${outcome.code} for $variant")
                    if (outcome.code == 429) {
                        break // Avoid burning additional quota on second variant
                    }
                }
                is BarcodeHttpOutcome.Success -> {
                    val product = parseUpcItemDbResponse(outcome.body)
                    if (product != null && product.cleanTitle.isNotBlank()) {
                        val enriched = runCatching {
                            gameEnricher(product.cleanTitle, product.detectedPlatform)
                        }.getOrNull()?.getOrNull()

                        val region = deduceRegion(product.detectedPlatform, primaryBarcode)

                        if (enriched != null) {
                            val normalizedPlatform = normalizePlatformName(
                                product.detectedPlatform ?: enriched.platform
                            )
                            val coverUrl = enriched.coverUrl.ifBlank { product.imageUrl }
                            val publisher = enriched.publisher
                                .takeIf { it.isNotBlank() && it != "Inconnu" }
                                ?: product.brand.orEmpty()
                            val game = GameItem(
                                title = enriched.title.ifBlank { product.cleanTitle },
                                platform = normalizedPlatform,
                                publisher = publisher,
                                releaseYear = enriched.releaseYear,
                                genre = enriched.genre,
                                format = enriched.format.ifBlank { deduceFormat(normalizedPlatform) },
                                region = region,
                                barcode = primaryBarcode,
                                estimatedValue = enriched.estimatedValue,
                                coverUrl = coverUrl,
                                notes = enriched.description
                            )
                            return BarcodeOnlineResult.Found(
                                barcode = primaryBarcode,
                                game = game,
                                source = "UPCitemdb & ${enriched.source}",
                                priceLooseEur = enriched.priceLooseEur,
                                priceCibEur = enriched.priceCibEur,
                                priceNewEur = enriched.priceNewEur,
                                priceChartingUrl = enriched.priceChartingUrl
                            )
                        } else {
                            // Even without secondary enrichment, return the clean UPCitemdb product
                            val normalizedPlatform = normalizePlatformName(product.detectedPlatform)
                            val game = GameItem(
                                title = product.cleanTitle,
                                platform = normalizedPlatform,
                                publisher = product.brand.orEmpty(),
                                format = deduceFormat(normalizedPlatform),
                                region = region,
                                barcode = primaryBarcode,
                                coverUrl = product.imageUrl
                            )
                            return BarcodeOnlineResult.Found(
                                barcode = primaryBarcode,
                                game = game,
                                source = "UPCitemdb"
                            )
                        }
                    }
                }
            }
        }

        // ==================== STEP C: Offline vs NotFoundOnline ====================
        return if (networkAttemptCount > 0 && networkErrorCount == networkAttemptCount) {
            BarcodeOnlineResult.Offline(primaryBarcode)
        } else {
            BarcodeOnlineResult.NotFoundOnline(primaryBarcode)
        }
    }

    private fun parsePriceChartingBarcodePage(
        html: String,
        finalUrl: String,
        searchedBarcode: String
    ): PriceChartingData? {
        if (html.isBlank()) return null

        val candidate = if (finalUrl.contains("/game/")) {
            PriceChartingScraper.parseDetailPage(
                html = html,
                defaultTitle = "",
                defaultConsole = "Autre",
                productUrl = finalUrl
            )
        } else {
            PriceChartingScraper.parseSearchPage(
                html = html,
                queryTitle = "",
                consoleHint = null,
                currentUrl = finalUrl
            )
        } ?: return null

        val title = candidate.gameTitle.trim()
        // Reject blank titles or titles that merely echo back the raw numeric barcode
        if (title.isEmpty() || BarcodeLookupUtil.normalize(title) == searchedBarcode) {
            return null
        }
        return candidate
    }

    private fun fetchPriceChartingUrl(url: String): BarcodeHttpOutcome {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9,fr-FR;q=0.8,fr;q=0.7")
                .build()

            priceChartingClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return BarcodeHttpOutcome.HttpError(response.code)
                }
                val body = response.body?.string().orEmpty()
                BarcodeHttpOutcome.Success(response.request.url.toString(), body)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            BarcodeHttpOutcome.NetworkError(e)
        } catch (e: Exception) {
            logWarn("Unexpected PriceCharting lookup error: ${e.message}")
            BarcodeHttpOutcome.HttpError(-1)
        }
    }

    private fun fetchUpcItemDbUrl(url: String): BarcodeHttpOutcome {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "GameDexApp/1.0 (Android)")
                .header("Accept", "application/json")
                .build()

            upcItemDbClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return BarcodeHttpOutcome.HttpError(response.code)
                }
                val body = response.body?.string().orEmpty()
                BarcodeHttpOutcome.Success(response.request.url.toString(), body)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            BarcodeHttpOutcome.NetworkError(e)
        } catch (e: Exception) {
            logWarn("Unexpected UPCitemdb lookup error: ${e.message}")
            BarcodeHttpOutcome.HttpError(-1)
        }
    }

    private fun deduceFormat(platform: String): String {
        val console = ConsoleCatalog.findByName(platform)
        if (console != null && console.defaultFormat.isNotBlank()) {
            return console.defaultFormat
        }
        val p = platform.lowercase()
        return when {
            p.contains("playstation") || p.contains("gamecube") || p.contains("wii") ||
                p.contains("xbox") || p.contains("dreamcast") || p.contains("saturn") -> "Disque"
            else -> "Cartouche"
        }
    }

    private fun logWarn(message: String) {
        runCatching { Log.w(TAG, message) }
    }

    // ==================== Lightweight, Pure-JVM Safe JSON Helpers ====================

    private fun extractJsonArraySlice(json: String, fieldName: String): String? {
        val keyIndex = findJsonKeyValueStart(json, fieldName) ?: return null
        if (keyIndex >= json.length || json[keyIndex] != '[') return null
        val endIndex = findMatchingDelimiter(json, keyIndex, '[', ']') ?: return null
        return json.substring(keyIndex, endIndex + 1)
    }

    private fun extractFirstJsonObject(arrayJson: String): String? {
        var i = 1 // skip '['
        while (i < arrayJson.length) {
            when (arrayJson[i]) {
                ' ', '\n', '\r', '\t' -> i++
                '{' -> {
                    val end = findMatchingDelimiter(arrayJson, i, '{', '}') ?: return null
                    return arrayJson.substring(i, end + 1)
                }
                else -> return null
            }
        }
        return null
    }

    private fun extractFirstJsonStringFromArray(arrayJson: String): String? {
        var i = 1 // skip '['
        while (i < arrayJson.length) {
            when (arrayJson[i]) {
                ' ', '\n', '\r', '\t' -> i++
                '"' -> return readJsonStringAt(arrayJson, i)?.first
                else -> return null
            }
        }
        return null
    }

    private fun extractJsonStringField(objectJson: String, fieldName: String): String? {
        val valueStart = findJsonKeyValueStart(objectJson, fieldName) ?: return null
        if (valueStart >= objectJson.length || objectJson[valueStart] != '"') return null
        return readJsonStringAt(objectJson, valueStart)?.first
    }

    /**
     * Finds the value start index for a top-level JSON key inside [json] (depth 1).
     */
    private fun findJsonKeyValueStart(json: String, targetKey: String): Int? {
        var depth = 0
        var i = 0
        while (i < json.length) {
            val c = json[i]
            when (c) {
                '{' -> {
                    depth++
                    i++
                }
                '}' -> {
                    depth--
                    i++
                }
                '[' -> {
                    depth++
                    i++
                }
                ']' -> {
                    depth--
                    i++
                }
                '"' -> {
                    val parsed = readJsonStringAt(json, i) ?: return null
                    val (strValue, nextIdx) = parsed
                    i = nextIdx
                    if (depth == 1) {
                        var j = i
                        while (j < json.length && json[j].isWhitespace()) j++
                        if (j < json.length && json[j] == ':') {
                            j++
                            while (j < json.length && json[j].isWhitespace()) j++
                            if (strValue == targetKey) {
                                return j
                            }
                        }
                    }
                }
                else -> i++
            }
        }
        return null
    }

    private fun findMatchingDelimiter(json: String, startIndex: Int, openChar: Char, closeChar: Char): Int? {
        var depth = 0
        var inString = false
        var escaped = false
        for (i in startIndex until json.length) {
            val c = json[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (c == '\\') {
                    escaped = true
                } else if (c == '"') {
                    inString = false
                }
            } else {
                when (c) {
                    '"' -> inString = true
                    openChar -> depth++
                    closeChar -> {
                        depth--
                        if (depth == 0) return i
                    }
                }
            }
        }
        return null
    }

    private fun readJsonStringAt(json: String, openQuoteIndex: Int): Pair<String, Int>? {
        if (openQuoteIndex >= json.length || json[openQuoteIndex] != '"') return null
        val sb = StringBuilder()
        var i = openQuoteIndex + 1
        while (i < json.length) {
            val c = json[i]
            if (c == '\\') {
                if (i + 1 >= json.length) return null
                when (val esc = json[i + 1]) {
                    '"' -> { sb.append('"'); i += 2 }
                    '\\' -> { sb.append('\\'); i += 2 }
                    '/' -> { sb.append('/'); i += 2 }
                    'b' -> { sb.append('\b'); i += 2 }
                    'f' -> { sb.append('\u000C'); i += 2 }
                    'n' -> { sb.append('\n'); i += 2 }
                    'r' -> { sb.append('\r'); i += 2 }
                    't' -> { sb.append('\t'); i += 2 }
                    'u' -> {
                        if (i + 5 < json.length) {
                            val hex = json.substring(i + 2, i + 6)
                            val codePoint = hex.toIntOrNull(16)
                            if (codePoint != null) {
                                sb.append(codePoint.toChar())
                                i += 6
                            } else {
                                sb.append(esc)
                                i += 2
                            }
                        } else {
                            return null
                        }
                    }
                    else -> { sb.append(esc); i += 2 }
                }
            } else if (c == '"') {
                return sb.toString() to (i + 1)
            } else {
                sb.append(c)
                i++
            }
        }
        return null
    }
}
