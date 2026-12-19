package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.request.ImageRequest
import com.example.ai.GameScraperService
import com.example.data.model.GameItem
import com.example.data.model.cleanNotes
import com.example.data.model.priceAlert
import com.example.ui.components.detail.GameDetailCollectorSection
import com.example.ui.components.detail.GameDetailDeleteConfirmDialog
import com.example.ui.components.detail.GameDetailHeaderSection
import com.example.ui.components.detail.GameDetailValuationSection
import com.example.ui.components.detail.GameDetailWishlistAlertSection
import com.example.ui.components.detail.GameShowcaseShareDialog
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameDetailSheet(
    game: GameItem,
    onDismiss: () -> Unit,
    onEdit: (GameItem) -> Unit,
    onToggleWishlist: (GameItem) -> Unit,
    onDelete: (String) -> Unit,
    onUpdatePriceCharting: (GameItem, () -> Unit) -> Unit = { _, done -> done() },
    onUpdateMaxPrice: (GameItem, Double, Boolean) -> Unit = { _, _, _ -> },
    onMarkReturned: (GameItem) -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showFullScreenCover by remember { mutableStateOf(false) }
    var showQuickPriceDialog by remember { mutableStateOf(false) }
    var showShowcaseShareDialog by remember { mutableStateOf(false) }
    var isScraping by remember { mutableStateOf(false) }
    var isUpdatingPrice by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val platformColor = remember(game.platform) { getPlatformColor(game.platform) }
    val completenessColor = remember(game.completeness) { getCompletenessColor(game.completeness) }
    val coverRequest = remember(context, game.coverUrl) {
        if (game.coverUrl.isNotBlank()) {
            ImageRequest.Builder(context)
                .data(game.coverUrl)
                .crossfade(true)
                .build()
        } else null
    }
    val subtitleMeta = remember(game.publisher, game.releaseYear, game.region) {
        listOfNotNull(
            game.publisher.ifBlank { null },
            if (game.releaseYear > 0) game.releaseYear.toString() else null,
            game.region.ifBlank { null }
        ).joinToString(" • ")
    }
    val parsedAlert = remember(game.isWishlist, game.notes) {
        if (game.isWishlist) game.priceAlert else null
    }
    val cleanNotesText = remember(game.notes) { game.cleanNotes }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("game_detail_sheet")
        ) {
            GameDetailHeaderSection(
                game = game,
                platformColor = platformColor,
                completenessColor = completenessColor,
                coverRequest = coverRequest,
                subtitleMeta = subtitleMeta,
                isScraping = isScraping,
                onScrape = {
                    if (isScraping) return@GameDetailHeaderSection
                    coroutineScope.launch {
                        isScraping = true
                        try {
                            val result = GameScraperService.scrapeGame(game.title, game.platform)
                            result.onSuccess { scraped ->
                                val updated = game.copy(
                                    coverUrl = if (scraped.coverUrl.isNotBlank()) scraped.coverUrl else game.coverUrl,
                                    publisher = if (game.publisher.isBlank() || game.publisher == "Inconnu") scraped.publisher else game.publisher,
                                    releaseYear = if (game.releaseYear == 2000 && scraped.releaseYear > 0) scraped.releaseYear else game.releaseYear,
                                    genre = if (game.genre.isBlank()) scraped.genre else game.genre,
                                    estimatedValue = if (game.estimatedValue == 0.0 || scraped.estimatedValue > 0.0) scraped.estimatedValue else game.estimatedValue,
                                    notes = if (game.notes.isBlank()) scraped.description else game.notes
                                )
                                onEdit(updated)
                                Toast.makeText(context, "Données, cote PriceCharting et jaquette scrappées !", Toast.LENGTH_SHORT).show()
                            }.onFailure {
                                Toast.makeText(context, "Échec : ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
                            }
                        } finally {
                            isScraping = false
                        }
                    }
                },
                onEdit = { onEdit(game) },
                onRequestDelete = { showDeleteConfirm = true },
                onDismiss = onDismiss,
                onOpenFullScreenCover = { showFullScreenCover = true }
            )

            Spacer(modifier = Modifier.height(20.dp))

            GameDetailValuationSection(
                game = game,
                isUpdatingPrice = isUpdatingPrice,
                onUpdatePriceCharting = {
                    if (!isUpdatingPrice) {
                        isUpdatingPrice = true
                        onUpdatePriceCharting(game) {
                            isUpdatingPrice = false
                        }
                    }
                }
            )

            GameDetailCollectorSection(
                game = game,
                onMarkReturned = onMarkReturned
            )

            GameDetailWishlistAlertSection(
                game = game,
                parsedAlert = parsedAlert,
                cleanNotesText = cleanNotesText,
                onEditMaxPrice = { showQuickPriceDialog = true },
                onToggleWishlist = onToggleWishlist
            )

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedButton(
                onClick = { showShowcaseShareDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("detail_share_showcase_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Partager la fiche (Image)",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    if (showFullScreenCover && game.coverUrl.isNotBlank()) {
        FullScreenCoverDialog(
            coverUrl = game.coverUrl,
            title = game.title,
            platform = game.platform,
            onDismiss = { showFullScreenCover = false }
        )
    }

    if (showDeleteConfirm) {
        GameDetailDeleteConfirmDialog(
            game = game,
            onDismiss = { showDeleteConfirm = false },
            onConfirmDelete = {
                showDeleteConfirm = false
                onDelete(game.id)
            }
        )
    }

    if (showQuickPriceDialog) {
        WishlistMaxPriceDialog(
            game = game,
            onDismiss = { showQuickPriceDialog = false },
            onSave = { newMaxPrice, alertEnabled ->
                onUpdateMaxPrice(game, newMaxPrice, alertEnabled)
                showQuickPriceDialog = false
            }
        )
    }

    if (showShowcaseShareDialog) {
        GameShowcaseShareDialog(
            game = game,
            onDismiss = { showShowcaseShareDialog = false }
        )
    }
}
