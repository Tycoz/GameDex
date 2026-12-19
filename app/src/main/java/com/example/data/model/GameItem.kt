package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class GameItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val platform: String = "",
    val genre: String = "",
    val releaseYear: Int = 2000,
    val publisher: String = "",
    val format: String = "Cartouche", // Cartouche, Disque, Coffret Collector, Dématérialisé
    val region: String = "PAL", // PAL, NTSC-U, NTSC-J, Region Free
    val barcode: String = "",
    val isWishlist: Boolean = false,
    val boxCondition: String = "Très bon état", // Neuf sous blister, Comme neuf, Très bon état, Bon état, Moyen, Mauvais, Sans boîte
    val manualCondition: String = "Présent & Parfait", // Présent & Parfait, Très bon, Usé, Sans notice
    val mediaCondition: String = "Parfait / Mint", // Parfait / Mint, Micro-rayures légères, Rayé mais lisible, HS
    val completeness: String = "CIB", // CIB (Complet en boîte), Boîte sans notice, Loose, Neuf scellé
    val purchasePrice: Double = 0.0,
    val estimatedValue: Double = 0.0,
    val purchaseDate: String = "",
    val rating: Int = 0, // 0..5
    val status: String = "Non commencé", // Non commencé, En cours, Terminé, 100%
    val notes: String = "",
    val coverUrl: String = "",
    // Collector extensions (backwards-compatible defaults for existing Firestore docs)
    val playStatus: String = PlayStatus.NONE.name,
    val loanedTo: String = "",
    val loanedDate: String = "",
    val saleStatus: String = SaleStatus.KEEP.name,
    val soldPrice: Double? = null,
    val soldDate: String = "",
    val editionType: String = EditionType.STANDARD.name,
    val provenance: String = "",
    val storageLocation: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val resolvedPlayStatus: PlayStatus
        get() {
            val parsed = PlayStatus.fromString(playStatus)
            if (parsed != PlayStatus.NONE) return parsed
            return PlayStatus.fromLegacyStatus(status)
        }

    @get:Exclude
    val resolvedSaleStatus: SaleStatus
        get() = SaleStatus.fromString(saleStatus)

    @get:Exclude
    val resolvedEditionType: EditionType
        get() = EditionType.fromString(editionType)

    @get:Exclude
    val isLoaned: Boolean
        get() = !isWishlist && !isSold && loanedTo.isNotBlank()

    @get:Exclude
    val isSold: Boolean
        get() = !isWishlist && resolvedSaleStatus == SaleStatus.SOLD

    @get:Exclude
    val isForSaleOrTrade: Boolean
        get() = !isWishlist && resolvedSaleStatus == SaleStatus.FOR_SALE_OR_TRADE

    @get:Exclude
    val isActiveCollectionGame: Boolean
        get() = !isWishlist && !isSold

    fun toCreateMap(userId: String): Map<String, Any> {
        val sanitized = sanitizedForFirestore()
        val map = mutableMapOf<String, Any>(
            "userId" to userId,
            "title" to sanitized.title,
            "platform" to sanitized.platform,
            "genre" to sanitized.genre,
            "releaseYear" to sanitized.releaseYear,
            "publisher" to sanitized.publisher,
            "format" to sanitized.format,
            "region" to sanitized.region,
            "barcode" to sanitized.barcode,
            "isWishlist" to sanitized.isWishlist,
            "boxCondition" to sanitized.boxCondition,
            "manualCondition" to sanitized.manualCondition,
            "mediaCondition" to sanitized.mediaCondition,
            "completeness" to sanitized.completeness,
            "purchasePrice" to sanitized.purchasePrice,
            "estimatedValue" to sanitized.estimatedValue,
            "purchaseDate" to sanitized.purchaseDate,
            "rating" to sanitized.rating,
            "status" to sanitized.status,
            "notes" to sanitized.notes,
            "coverUrl" to sanitized.coverUrl,
            "playStatus" to sanitized.playStatus,
            "loanedTo" to sanitized.loanedTo,
            "loanedDate" to sanitized.loanedDate,
            "saleStatus" to sanitized.saleStatus,
            "soldDate" to sanitized.soldDate,
            "editionType" to sanitized.editionType,
            "provenance" to sanitized.provenance,
            "storageLocation" to sanitized.storageLocation,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        sanitized.soldPrice?.let { map["soldPrice"] = it }
        return map
    }

    fun toUpdateMap(): Map<String, Any> {
        val sanitized = sanitizedForFirestore()
        val map = mutableMapOf<String, Any>(
            "title" to sanitized.title,
            "platform" to sanitized.platform,
            "genre" to sanitized.genre,
            "releaseYear" to sanitized.releaseYear,
            "publisher" to sanitized.publisher,
            "format" to sanitized.format,
            "region" to sanitized.region,
            "barcode" to sanitized.barcode,
            "isWishlist" to sanitized.isWishlist,
            "boxCondition" to sanitized.boxCondition,
            "manualCondition" to sanitized.manualCondition,
            "mediaCondition" to sanitized.mediaCondition,
            "completeness" to sanitized.completeness,
            "purchasePrice" to sanitized.purchasePrice,
            "estimatedValue" to sanitized.estimatedValue,
            "purchaseDate" to sanitized.purchaseDate,
            "rating" to sanitized.rating,
            "status" to sanitized.status,
            "notes" to sanitized.notes,
            "coverUrl" to sanitized.coverUrl,
            "playStatus" to sanitized.playStatus,
            "loanedTo" to sanitized.loanedTo,
            "loanedDate" to sanitized.loanedDate,
            "saleStatus" to sanitized.saleStatus,
            "soldDate" to sanitized.soldDate,
            "editionType" to sanitized.editionType,
            "provenance" to sanitized.provenance,
            "storageLocation" to sanitized.storageLocation,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val safeSoldPrice = sanitized.soldPrice
        if (safeSoldPrice != null) {
            map["soldPrice"] = safeSoldPrice
        } else {
            map["soldPrice"] = FieldValue.delete()
        }
        return map
    }

    fun sanitizedForFirestore(): GameItem {
        val safePurchase = if (purchasePrice.isFinite()) purchasePrice.coerceAtLeast(0.0) else 0.0
        val safeEstimated = if (estimatedValue.isFinite()) estimatedValue.coerceAtLeast(0.0) else 0.0
        val safePlayStatus = PlayStatus.fromString(playStatus).name
        val safeSaleStatus = if (isWishlist) SaleStatus.KEEP else SaleStatus.fromString(saleStatus)
        val safeSoldPrice = if (safeSaleStatus == SaleStatus.SOLD) {
            soldPrice?.takeIf { it.isFinite() }?.coerceAtLeast(0.0)
        } else {
            null
        }
        val safeSoldDate = if (safeSaleStatus == SaleStatus.SOLD) {
            soldDate.trim().take(MAX_TINY_TEXT_LENGTH)
        } else {
            ""
        }
        val safeLoanedTo = if (isWishlist || safeSaleStatus == SaleStatus.SOLD) {
            ""
        } else {
            loanedTo.trim().take(MAX_COLLECTOR_TEXT_LENGTH)
        }
        val safeLoanedDate = if (safeLoanedTo.isBlank()) {
            ""
        } else {
            loanedDate.trim().take(MAX_TINY_TEXT_LENGTH)
        }
        val safeEditionType = EditionType.fromString(editionType).name
        return copy(
            title = title.trim().ifBlank { "Jeu sans titre" }.take(MAX_TITLE_LENGTH),
            platform = platform.trim().ifBlank { "Autre" }.take(MAX_PLATFORM_LENGTH),
            genre = genre.trim().take(MAX_SHORT_TEXT_LENGTH),
            publisher = publisher.trim().take(MAX_PUBLISHER_LENGTH),
            format = format.trim().take(MAX_SHORT_TEXT_LENGTH),
            region = region.trim().take(MAX_TINY_TEXT_LENGTH),
            barcode = barcode.trim().take(MAX_SHORT_TEXT_LENGTH),
            boxCondition = boxCondition.trim().take(MAX_SHORT_TEXT_LENGTH),
            manualCondition = manualCondition.trim().take(MAX_SHORT_TEXT_LENGTH),
            mediaCondition = mediaCondition.trim().take(MAX_SHORT_TEXT_LENGTH),
            completeness = completeness.trim().take(MAX_SHORT_TEXT_LENGTH),
            purchasePrice = safePurchase,
            estimatedValue = safeEstimated,
            purchaseDate = purchaseDate.trim().take(MAX_TINY_TEXT_LENGTH),
            rating = rating.coerceIn(0, 5),
            status = status.trim().take(MAX_TINY_TEXT_LENGTH),
            notes = notes.trim().take(MAX_NOTES_LENGTH),
            coverUrl = coverUrl.trim().take(MAX_COVER_URL_LENGTH),
            playStatus = safePlayStatus,
            loanedTo = safeLoanedTo,
            loanedDate = safeLoanedDate,
            saleStatus = safeSaleStatus.name,
            soldPrice = safeSoldPrice,
            soldDate = safeSoldDate,
            editionType = safeEditionType,
            provenance = provenance.trim().take(MAX_COLLECTOR_TEXT_LENGTH),
            storageLocation = storageLocation.trim().take(MAX_COLLECTOR_TEXT_LENGTH)
        )
    }

    companion object {
        const val MAX_TITLE_LENGTH = 150
        const val MAX_PLATFORM_LENGTH = 50
        const val MAX_PUBLISHER_LENGTH = 100
        const val MAX_SHORT_TEXT_LENGTH = 50
        const val MAX_TINY_TEXT_LENGTH = 30
        const val MAX_COLLECTOR_TEXT_LENGTH = 100
        const val MAX_NOTES_LENGTH = 1000
        const val MAX_COVER_URL_LENGTH = 500
    }
}
