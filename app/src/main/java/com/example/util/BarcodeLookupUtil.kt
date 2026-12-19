package com.example.util

import com.example.data.model.GameItem

/**
 * Result of an instant offline barcode lookup against the user's in-memory game library.
 */
sealed interface BarcodeLookupResult {
    val barcode: String

    data class FoundInCollection(
        val matches: List<GameItem>,
        override val barcode: String
    ) : BarcodeLookupResult

    data class FoundInWishlist(
        val matches: List<GameItem>,
        override val barcode: String
    ) : BarcodeLookupResult

    data class FoundInBoth(
        val collectionMatches: List<GameItem>,
        val wishlistMatches: List<GameItem>,
        override val barcode: String
    ) : BarcodeLookupResult

    data class NotFound(
        override val barcode: String
    ) : BarcodeLookupResult
}

/**
 * Pure offline EAN/UPC barcode normalizer and local library matcher.
 * Performs zero network calls and handles UPC-A (12 digits) <-> EAN-13 (leading '0', 13 digits) equivalence.
 */
object BarcodeLookupUtil {

    private val NON_DIGIT_REGEX = Regex("[^0-9]")

    /**
     * Strips spaces, hyphens, and any non-numeric characters from a barcode string.
     */
    fun normalize(rawBarcode: String): String {
        return rawBarcode.replace(NON_DIGIT_REGEX, "")
    }

    /**
     * Produces a canonical comparison key where a 13-digit EAN-13 starting with '0'
     * is treated as equivalent to its 12-digit UPC-A counterpart.
     */
    fun canonicalKey(rawBarcode: String): String {
        val digits = normalize(rawBarcode)
        return if (digits.length == 13 && digits.startsWith('0')) {
            digits.substring(1)
        } else {
            digits
        }
    }

    /**
     * Returns true when two raw barcode strings represent the same EAN/UPC product code.
     */
    fun codesMatch(first: String, second: String): Boolean {
        val firstKey = canonicalKey(first)
        if (firstKey.isEmpty()) return false
        val secondKey = canonicalKey(second)
        return firstKey == secondKey
    }

    /**
     * Searches the local synchronized list of games (Collection + Wishlist) for a scanned barcode.
     */
    fun lookup(rawBarcode: String, games: List<GameItem>): BarcodeLookupResult {
        val normalizedBarcode = normalize(rawBarcode)
        if (normalizedBarcode.isEmpty()) {
            return BarcodeLookupResult.NotFound(barcode = rawBarcode.trim())
        }

        val targetKey = canonicalKey(normalizedBarcode)
        val collectionMatches = mutableListOf<GameItem>()
        val wishlistMatches = mutableListOf<GameItem>()

        for (game in games) {
            if (game.barcode.isBlank()) continue
            if (canonicalKey(game.barcode) == targetKey) {
                if (game.isWishlist) {
                    wishlistMatches.add(game)
                } else {
                    collectionMatches.add(game)
                }
            }
        }

        return when {
            collectionMatches.isNotEmpty() && wishlistMatches.isNotEmpty() -> {
                BarcodeLookupResult.FoundInBoth(
                    collectionMatches = collectionMatches,
                    wishlistMatches = wishlistMatches,
                    barcode = normalizedBarcode
                )
            }
            collectionMatches.isNotEmpty() -> {
                BarcodeLookupResult.FoundInCollection(
                    matches = collectionMatches,
                    barcode = normalizedBarcode
                )
            }
            wishlistMatches.isNotEmpty() -> {
                BarcodeLookupResult.FoundInWishlist(
                    matches = wishlistMatches,
                    barcode = normalizedBarcode
                )
            }
            else -> {
                BarcodeLookupResult.NotFound(barcode = normalizedBarcode)
            }
        }
    }
}
