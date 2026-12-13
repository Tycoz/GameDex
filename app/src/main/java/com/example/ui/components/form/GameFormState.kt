package com.example.ui.components.form

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.data.model.ConsoleCatalog
import com.example.data.model.ConsolePlatform
import com.example.data.model.GameItem
import com.example.data.model.PriceAlert
import com.example.data.model.cleanNotes
import com.example.data.model.priceAlert
import com.example.data.model.withPriceAlert
import java.util.Locale

@Stable
internal class GameFormState(
    private val initialGame: GameItem?,
    defaultIsWishlist: Boolean
) {
    private val initialAlert = initialGame?.priceAlert

    val isEditingExisting: Boolean = initialGame != null && initialGame.id.isNotBlank()

    var title by mutableStateOf(initialGame?.title ?: "")
    var platform by mutableStateOf(initialGame?.platform ?: "Nintendo 64")
    var isWishlist by mutableStateOf(initialGame?.isWishlist ?: defaultIsWishlist)
    var completeness by mutableStateOf(initialGame?.completeness ?: "CIB")
    var format by mutableStateOf(initialGame?.format ?: "Cartouche")
    var region by mutableStateOf(initialGame?.region ?: "PAL")
    var releaseYearText by mutableStateOf(
        if ((initialGame?.releaseYear ?: 0) > 0) initialGame?.releaseYear.toString() else "1998"
    )
    var genre by mutableStateOf(initialGame?.genre ?: "")
    var publisher by mutableStateOf(initialGame?.publisher ?: "")
    var barcode by mutableStateOf(initialGame?.barcode ?: "")

    var boxCondition by mutableStateOf(initialGame?.boxCondition ?: "Très bon état")
    var manualCondition by mutableStateOf(initialGame?.manualCondition ?: "Présent & Parfait")
    var mediaCondition by mutableStateOf(initialGame?.mediaCondition ?: "Parfait / Mint")

    var purchasePriceText by mutableStateOf(
        if ((initialGame?.purchasePrice ?: 0.0) > 0.0) initialGame?.purchasePrice.toString() else "0"
    )
    var estimatedValueText by mutableStateOf(
        if ((initialGame?.estimatedValue ?: 0.0) > 0.0) initialGame?.estimatedValue.toString() else "30"
    )
    var purchaseDate by mutableStateOf(initialGame?.purchaseDate ?: "")

    var rating by mutableIntStateOf(initialGame?.rating ?: 4)
    var status by mutableStateOf(initialGame?.status ?: "Non commencé")
    var notes by mutableStateOf(initialGame?.cleanNotes ?: "")
    var coverUrl by mutableStateOf(initialGame?.coverUrl ?: "")

    var maxTargetPriceText by mutableStateOf(
        if ((initialAlert?.maxTargetPrice ?: 0.0) > 0.0) initialAlert?.maxTargetPrice.toString() else ""
    )
    var isPriceAlertEnabled by mutableStateOf(initialAlert?.isEnabled ?: false)

    var titleError by mutableStateOf(false)

    fun onTitleChanged(newTitle: String) {
        title = newTitle
        if (newTitle.isNotBlank()) titleError = false
    }

    fun applyPopularPlatform(plat: String) {
        platform = plat
        ConsoleCatalog.findByName(plat)?.let { c ->
            if (format.isBlank() || format == "Cartouche" || format == "Disque") {
                format = c.defaultFormat
            }
            if (releaseYearText == "1998" || releaseYearText.isBlank() || releaseYearText == "0") {
                releaseYearText = c.releaseYear.toString()
            }
        }
    }

    fun applyConsole(console: ConsolePlatform) {
        platform = console.name
        if (format.isBlank() || format == "Cartouche" || format == "Disque") {
            format = console.defaultFormat
        }
        if (releaseYearText == "1998" || releaseYearText.isBlank() || releaseYearText == "0") {
            releaseYearText = console.releaseYear.toString()
        }
    }

    fun applyScannedGame(scannedGame: GameItem) {
        title = scannedGame.title
        platform = scannedGame.platform
        completeness = scannedGame.completeness
        format = scannedGame.format
        region = scannedGame.region
        if (scannedGame.releaseYear > 0) releaseYearText = scannedGame.releaseYear.toString()
        if (scannedGame.genre.isNotBlank()) genre = scannedGame.genre
        if (scannedGame.publisher.isNotBlank()) publisher = scannedGame.publisher
        if (scannedGame.barcode.isNotBlank()) barcode = scannedGame.barcode
        if (scannedGame.boxCondition.isNotBlank()) boxCondition = scannedGame.boxCondition
        if (scannedGame.manualCondition.isNotBlank()) manualCondition = scannedGame.manualCondition
        if (scannedGame.mediaCondition.isNotBlank()) mediaCondition = scannedGame.mediaCondition
        if (scannedGame.estimatedValue > 0.0) estimatedValueText = scannedGame.estimatedValue.toString()
        if (scannedGame.purchasePrice > 0.0) purchasePriceText = scannedGame.purchasePrice.toString()
        if (scannedGame.notes.isNotBlank()) notes = scannedGame.notes
        if (scannedGame.coverUrl.isNotBlank()) coverUrl = scannedGame.coverUrl
        titleError = false
    }

    fun applyScrapedFields(
        scrapedTitle: String,
        scrapedPlatform: String,
        scrapedPublisher: String,
        scrapedReleaseYear: Int,
        scrapedCoverUrl: String,
        scrapedGenre: String,
        scrapedFormat: String,
        scrapedEstimatedValue: Double,
        scrapedDescription: String
    ) {
        title = scrapedTitle
        if (scrapedPlatform != "Autre") platform = scrapedPlatform
        if (scrapedPublisher.isNotBlank()) publisher = scrapedPublisher
        if (scrapedReleaseYear > 0) releaseYearText = scrapedReleaseYear.toString()
        if (scrapedCoverUrl.isNotBlank()) coverUrl = scrapedCoverUrl
        if (scrapedGenre.isNotBlank()) genre = scrapedGenre
        format = scrapedFormat
        if (scrapedEstimatedValue > 0.0) {
            estimatedValueText = String.format(Locale.US, "%.2f", scrapedEstimatedValue)
        }
        if (notes.isBlank() && scrapedDescription.isNotBlank()) notes = scrapedDescription
    }

    fun validateAndBuildGame(): GameItem? {
        if (title.isBlank()) {
            titleError = true
            return null
        }

        val price = purchasePriceText.trim().replace(',', '.').replace(" ", "").toDoubleOrNull() ?: 0.0
        val value = estimatedValueText.trim().replace(',', '.').replace(" ", "").toDoubleOrNull() ?: 0.0
        val year = releaseYearText.trim().toIntOrNull() ?: 2000

        val maxPrice = maxTargetPriceText.trim().replace(',', '.').replace(" ", "").toDoubleOrNull() ?: 0.0
        val updatedAlert = (initialAlert ?: PriceAlert()).copy(
            maxTargetPrice = maxPrice,
            isEnabled = isWishlist && isPriceAlertEnabled && maxPrice > 0.0
        )

        return (initialGame ?: GameItem()).copy(
            title = title.trim(),
            platform = platform.trim(),
            isWishlist = isWishlist,
            completeness = completeness.trim(),
            format = format.trim(),
            region = region.trim(),
            releaseYear = year,
            genre = genre.trim(),
            publisher = publisher.trim(),
            barcode = barcode.trim(),
            boxCondition = boxCondition.trim(),
            manualCondition = manualCondition.trim(),
            mediaCondition = mediaCondition.trim(),
            purchasePrice = price,
            estimatedValue = value,
            purchaseDate = purchaseDate.trim(),
            rating = rating,
            status = status.trim(),
            notes = notes.trim(),
            coverUrl = coverUrl.trim()
        ).withPriceAlert(updatedAlert)
    }
}

@Composable
internal fun rememberGameFormState(
    initialGame: GameItem?,
    defaultIsWishlist: Boolean
): GameFormState = remember(initialGame, defaultIsWishlist) {
    GameFormState(initialGame = initialGame, defaultIsWishlist = defaultIsWishlist)
}
