package com.example.util

import com.example.data.model.GameItem
import com.example.data.model.maxTargetPrice
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Generates pre-filtered marketplace search URLs (Vinted, Leboncoin, eBay France & eBay Sold Listings)
 * for Wishlist games, incorporating title, console, optional CIB keyword,
 * maximum target price, and newest-first / recently-ended sorting.
 */
object MarketplaceSearchUrlBuilder {

    private const val VINTED_BASE_URL = "https://www.vinted.fr/catalog"
    private const val LEBONCOIN_BASE_URL = "https://www.leboncoin.fr/recherche"
    private const val EBAY_FR_BASE_URL = "https://www.ebay.fr/sch/i.html"

    /**
     * Builds the clean search query combining game title, console name,
     * and optional "complet" keyword when desired completeness is CIB.
     */
    fun buildSearchQuery(
        title: String,
        console: String,
        completeness: String = ""
    ): String {
        val cleanTitle = title.trim().replace(Regex("\\s+"), " ")
        val cleanConsole = console.trim().replace(Regex("\\s+"), " ")
        val parts = mutableListOf<String>()

        if (cleanTitle.isNotEmpty()) {
            parts.add(cleanTitle)
        }
        if (cleanConsole.isNotEmpty() &&
            !cleanConsole.equals("Autre", ignoreCase = true) &&
            !cleanTitle.contains(cleanConsole, ignoreCase = true)
        ) {
            parts.add(cleanConsole)
        }
        if (completeness.contains("CIB", ignoreCase = true)) {
            val combined = parts.joinToString(" ")
            if (!combined.contains("complet", ignoreCase = true) &&
                !combined.contains("boite", ignoreCase = true) &&
                !combined.contains("boîte", ignoreCase = true)
            ) {
                parts.add("complet")
            }
        }
        return parts.joinToString(" ").trim()
    }

    /**
     * RFC-3986 / encodeURIComponent-compatible UTF-8 percent-encoding (spaces as %20).
     */
    fun encodeQueryComponent(value: String): String {
        if (value.isEmpty()) return ""
        return URLEncoder.encode(value, "UTF-8")
            .replace("+", "%20")
            .replace("%21", "!")
            .replace("%27", "'")
            .replace("%28", "(")
            .replace("%29", ")")
            .replace("%7E", "~")
    }

    /**
     * Formats a positive max price for URL query parameters (e.g. 20.0 -> "20", 24.5 -> "24.5").
     */
    fun formatPriceParam(maxPrice: Double): String {
        if (!maxPrice.isFinite() || maxPrice <= 0.0) return ""
        val roundedInt = maxPrice.roundToLong()
        return if (abs(maxPrice - roundedInt.toDouble()) < 0.005) {
            roundedInt.toString()
        } else {
            String.format(Locale.US, "%.2f", maxPrice).trimEnd('0').trimEnd('.')
        }
    }

    /**
     * Formats a positive max price for compact French button labels (e.g. "20 €" or "24,50 €").
     */
    fun formatCompactEuro(maxPrice: Double): String {
        if (!maxPrice.isFinite() || maxPrice <= 0.0) return ""
        val roundedInt = maxPrice.roundToLong()
        return if (abs(maxPrice - roundedInt.toDouble()) < 0.005) {
            "$roundedInt €"
        } else {
            String.format(Locale.FRANCE, "%.2f €", maxPrice)
        }
    }

    /**
     * Builds a Vinted France catalog search URL sorted by newest first,
     * applying price_to only when maxPrice > 0.
     */
    fun buildVintedUrl(
        title: String,
        console: String,
        maxPrice: Double = 0.0,
        completeness: String = ""
    ): String {
        val query = buildSearchQuery(title = title, console = console, completeness = completeness)
        val params = mutableListOf<String>()
        params.add("search_text=${encodeQueryComponent(query)}")
        val priceParam = formatPriceParam(maxPrice)
        if (priceParam.isNotEmpty()) {
            params.add("price_to=$priceParam")
        }
        params.add("order=newest_first")
        return "$VINTED_BASE_URL?${params.joinToString("&")}"
    }

    /**
     * Builds an eBay France search URL sorted by newly listed (_sop=10),
     * applying _udhi only when maxPrice > 0 and optional EU/France location filter (LH_PrefLoc=1).
     */
    fun buildEbayUrl(
        title: String,
        console: String,
        maxPrice: Double = 0.0,
        completeness: String = "",
        preferEuLocation: Boolean = true
    ): String {
        val query = buildSearchQuery(title = title, console = console, completeness = completeness)
        val params = mutableListOf<String>()
        params.add("_nkw=${encodeQueryComponent(query)}")
        val priceParam = formatPriceParam(maxPrice)
        if (priceParam.isNotEmpty()) {
            params.add("_udhi=$priceParam")
        }
        params.add("_sop=10")
        if (preferEuLocation) {
            params.add("LH_PrefLoc=1")
        }
        return "$EBAY_FR_BASE_URL?${params.joinToString("&")}"
    }

    /**
     * Builds a Leboncoin video games category (category=43) search URL sorted by newest first,
     * applying `price=min-<roundedInt>` only when maxPrice > 0.
     */
    fun buildLeboncoinSearchUrl(
        title: String,
        console: String,
        maxPrice: Double = 0.0,
        completeness: String = ""
    ): String {
        val query = buildSearchQuery(title = title, console = console, completeness = completeness)
        val params = mutableListOf<String>()
        params.add("category=43")
        params.add("text=${encodeQueryComponent(query)}")
        params.add("sort=time")
        params.add("order=desc")
        if (maxPrice.isFinite() && maxPrice > 0.0) {
            val roundedMax = maxPrice.roundToLong().coerceAtLeast(1L)
            params.add("price=min-$roundedMax")
        }
        return "$LEBONCOIN_BASE_URL?${params.joinToString("&")}"
    }

    /**
     * Builds an eBay France completed & sold listings URL (`LH_Sold=1&LH_Complete=1&_sop=13`)
     * to check real recent sale prices.
     */
    fun buildEbaySoldListingsUrl(
        title: String,
        console: String,
        completeness: String = ""
    ): String {
        val query = buildSearchQuery(title = title, console = console, completeness = completeness)
        val params = listOf(
            "_nkw=${encodeQueryComponent(query)}",
            "LH_Sold=1",
            "LH_Complete=1",
            "_sop=13"
        )
        return "$EBAY_FR_BASE_URL?${params.joinToString("&")}"
    }
}

fun GameItem.buildVintedSearchUrl(): String =
    MarketplaceSearchUrlBuilder.buildVintedUrl(
        title = title,
        console = platform,
        maxPrice = maxTargetPrice,
        completeness = completeness
    )

fun GameItem.buildEbaySearchUrl(): String =
    MarketplaceSearchUrlBuilder.buildEbayUrl(
        title = title,
        console = platform,
        maxPrice = maxTargetPrice,
        completeness = completeness,
        preferEuLocation = true
    )

fun GameItem.buildLeboncoinSearchUrl(): String =
    MarketplaceSearchUrlBuilder.buildLeboncoinSearchUrl(
        title = title,
        console = platform,
        maxPrice = maxTargetPrice,
        completeness = completeness
    )

fun GameItem.buildEbaySoldListingsUrl(): String =
    MarketplaceSearchUrlBuilder.buildEbaySoldListingsUrl(
        title = title,
        console = platform,
        completeness = completeness
    )
