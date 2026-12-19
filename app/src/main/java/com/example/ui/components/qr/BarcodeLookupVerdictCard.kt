package com.example.ui.components.qr

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ai.BarcodeOnlineResult
import com.example.data.model.GameItem
import com.example.data.model.maxTargetPrice
import com.example.ui.components.getCompletenessColor
import com.example.ui.components.getPlatformColor
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldDarkText
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.LocalIsDarkTheme
import com.example.util.BarcodeLookupResult
import com.example.util.CurrencyFormatUtil

/**
 * UI state of the automatic online barcode lookup triggered when a scanned EAN/UPC
 * is absent from the user's local Collection and Wishlist.
 */
internal sealed interface BarcodeOnlineUiState {
    data object Idle : BarcodeOnlineUiState
    data object Loading : BarcodeOnlineUiState
    data class Resolved(val result: BarcodeOnlineResult) : BarcodeOnlineUiState
}

/**
 * Verdict card displayed immediately after an offline barcode scan.
 * Shows Collection matches (green), Wishlist matches (amber), both, or automatic online resolution
 * with enriched preview + quick actions when absent locally, plus a persistent
 * "Scanner un autre jeu" button to resume scanning without closing the sheet.
 */
@Composable
internal fun BarcodeLookupVerdictCard(
    result: BarcodeLookupResult,
    onlineState: BarcodeOnlineUiState = BarcodeOnlineUiState.Idle,
    onOpenGameDetail: (GameItem) -> Unit,
    onTransferWishlistToCollection: (GameItem) -> Unit,
    onAddGameToCollection: (GameItem) -> Unit,
    onAddGameToWishlist: (GameItem) -> Unit,
    onSwitchToPhotoAi: (barcode: String) -> Unit,
    onScanAnother: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val amberTextColor = if (isDark) AmberGold else AmberGoldDarkText
    val resolvedOnline = (onlineState as? BarcodeOnlineUiState.Resolved)?.result
    val onlineFound = resolvedOnline as? BarcodeOnlineResult.Found

    val borderColor = when (result) {
        is BarcodeLookupResult.FoundInCollection -> EmeraldMint.copy(alpha = 0.55f)
        is BarcodeLookupResult.FoundInWishlist -> AmberGold.copy(alpha = 0.60f)
        is BarcodeLookupResult.FoundInBoth -> BrandPrimary.copy(alpha = 0.55f)
        is BarcodeLookupResult.NotFound -> {
            if (onlineFound != null) BrandPrimary.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outlineVariant
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("barcode_verdict_card"),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.25.dp, borderColor),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Verdict Badge Header + Scanned EAN/UPC number
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (result) {
                    is BarcodeLookupResult.FoundInCollection -> VerdictBadge(
                        text = "Déjà dans votre Collection",
                        icon = Icons.Default.CheckCircle,
                        accentColor = EmeraldMint,
                        tag = "verdict_badge_collection"
                    )
                    is BarcodeLookupResult.FoundInWishlist -> VerdictBadge(
                        text = "Dans votre Wishlist",
                        icon = Icons.Default.Bookmark,
                        accentColor = amberTextColor,
                        containerColor = AmberGold.copy(alpha = 0.18f),
                        tag = "verdict_badge_wishlist"
                    )
                    is BarcodeLookupResult.FoundInBoth -> VerdictBadge(
                        text = "Collection & Wishlist",
                        icon = Icons.Default.CheckCircle,
                        accentColor = BrandPrimary,
                        tag = "verdict_badge_both"
                    )
                    is BarcodeLookupResult.NotFound -> {
                        if (onlineFound != null) {
                            VerdictBadge(
                                text = "Jeu identifié en ligne",
                                icon = Icons.Default.AutoAwesome,
                                accentColor = BrandPrimary,
                                tag = "verdict_badge_online_found"
                            )
                        } else {
                            VerdictBadge(
                                text = "Absent de votre ludothèque",
                                icon = Icons.Default.Info,
                                accentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                tag = "verdict_badge_not_found"
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "EAN / UPC : ${result.barcode}",
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("barcode_detected_value")
            )

            Spacer(modifier = Modifier.height(12.dp))

            when (result) {
                is BarcodeLookupResult.FoundInCollection -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        result.matches.forEach { game ->
                            MatchedGameRow(
                                game = game,
                                isWishlist = false,
                                amberTextColor = amberTextColor,
                                onOpenDetail = { onOpenGameDetail(game) },
                                onTransferToCollection = null
                            )
                        }
                    }
                }

                is BarcodeLookupResult.FoundInWishlist -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        result.matches.forEach { game ->
                            MatchedGameRow(
                                game = game,
                                isWishlist = true,
                                amberTextColor = amberTextColor,
                                onOpenDetail = { onOpenGameDetail(game) },
                                onTransferToCollection = { onTransferWishlistToCollection(game) }
                            )
                        }
                    }
                }

                is BarcodeLookupResult.FoundInBoth -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Possédé(s) dans votre Collection (${result.collectionMatches.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldMint
                        )
                        result.collectionMatches.forEach { game ->
                            MatchedGameRow(
                                game = game,
                                isWishlist = false,
                                amberTextColor = amberTextColor,
                                onOpenDetail = { onOpenGameDetail(game) },
                                onTransferToCollection = null
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Présent(s) dans votre Wishlist (${result.wishlistMatches.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = amberTextColor
                        )
                        result.wishlistMatches.forEach { game ->
                            MatchedGameRow(
                                game = game,
                                isWishlist = true,
                                amberTextColor = amberTextColor,
                                onOpenDetail = { onOpenGameDetail(game) },
                                onTransferToCollection = { onTransferWishlistToCollection(game) }
                            )
                        }
                    }
                }

                is BarcodeLookupResult.NotFound -> {
                    NotFoundOnlineResolutionSection(
                        barcode = result.barcode,
                        onlineState = onlineState,
                        onAddGameToCollection = onAddGameToCollection,
                        onAddGameToWishlist = onAddGameToWishlist,
                        onSwitchToPhotoAi = { onSwitchToPhotoAi(result.barcode) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Resume camera without dismissing dialog
            OutlinedButton(
                onClick = onScanAnother,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_scan_another_game"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Scanner un autre jeu", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun NotFoundOnlineResolutionSection(
    barcode: String,
    onlineState: BarcodeOnlineUiState,
    onAddGameToCollection: (GameItem) -> Unit,
    onAddGameToWishlist: (GameItem) -> Unit,
    onSwitchToPhotoAi: () -> Unit
) {
    when (onlineState) {
        is BarcodeOnlineUiState.Loading -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("barcode_online_loading")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = BrandPrimary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Recherche des infos du jeu en ligne…",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            ManualNotFoundActions(
                barcode = barcode,
                onAddGameToCollection = onAddGameToCollection,
                onAddGameToWishlist = onAddGameToWishlist,
                onSwitchToPhotoAi = onSwitchToPhotoAi
            )
        }

        is BarcodeOnlineUiState.Resolved -> {
            when (val onlineResult = onlineState.result) {
                is BarcodeOnlineResult.Found -> {
                    OnlineResolvedGamePreviewCard(found = onlineResult)

                    Spacer(modifier = Modifier.height(12.dp))

                    // Action 1: Add pre-filled game to Collection
                    Button(
                        onClick = {
                            onAddGameToCollection(
                                onlineResult.game.copy(
                                    barcode = onlineResult.barcode,
                                    isWishlist = false
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("barcode_add_to_collection_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandPrimary,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ajouter à la Collection", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Action 2: Add pre-filled game to Wishlist
                    Button(
                        onClick = {
                            onAddGameToWishlist(
                                onlineResult.game.copy(
                                    barcode = onlineResult.barcode,
                                    isWishlist = true
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("barcode_add_to_wishlist_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberGold,
                            contentColor = Color.Black
                        )
                    ) {
                        Icon(Icons.Default.Bookmark, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ajouter à la Wishlist", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }

                is BarcodeOnlineResult.Offline -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("barcode_online_offline_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.WifiOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Mode hors ligne — impossible de récupérer la fiche en ligne. Vous pouvez saisir le jeu avec le code-barres pré-rempli.",
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    ManualNotFoundActions(
                        barcode = barcode,
                        onAddGameToCollection = onAddGameToCollection,
                        onAddGameToWishlist = onAddGameToWishlist,
                        onSwitchToPhotoAi = onSwitchToPhotoAi
                    )
                }

                is BarcodeOnlineResult.NotFoundOnline -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("barcode_online_not_found_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Code-barres inconnu en ligne. Photographiez la jaquette (IA) ou saisissez le jeu manuellement avec le code pré-rempli.",
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    ManualNotFoundActions(
                        barcode = barcode,
                        onAddGameToCollection = onAddGameToCollection,
                        onAddGameToWishlist = onAddGameToWishlist,
                        onSwitchToPhotoAi = onSwitchToPhotoAi
                    )
                }
            }
        }

        is BarcodeOnlineUiState.Idle -> {
            Text(
                text = "Aucun jeu avec ce code-barres n'est enregistré dans votre Collection ni votre Wishlist.",
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            ManualNotFoundActions(
                barcode = barcode,
                onAddGameToCollection = onAddGameToCollection,
                onAddGameToWishlist = onAddGameToWishlist,
                onSwitchToPhotoAi = onSwitchToPhotoAi
            )
        }
    }
}

@Composable
private fun OnlineResolvedGamePreviewCard(found: BarcodeOnlineResult.Found) {
    val context = LocalContext.current
    val game = found.game
    val platformColor = remember(game.platform) { getPlatformColor(game.platform) }
    val coverRequest = remember(context, game.coverUrl) {
        if (game.coverUrl.isNotBlank()) {
            ImageRequest.Builder(context)
                .data(game.coverUrl)
                .crossfade(true)
                .build()
        } else null
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, BrandPrimary.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("barcode_online_preview_card")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(width = 64.dp, height = 86.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(platformColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (coverRequest != null) {
                        AsyncImage(
                            model = coverRequest,
                            contentDescription = "Jaquette ${game.title}",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.SportsEsports,
                            contentDescription = null,
                            tint = platformColor,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = game.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(5.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = platformColor.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(5.dp)
                        ) {
                            Text(
                                text = game.platform.ifBlank { "Autre" },
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = platformColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (game.region.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(5.dp)
                            ) {
                                Text(
                                    text = game.region,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    if (game.estimatedValue > 0.0) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Cote estimée : ${CurrencyFormatUtil.formatEuro(game.estimatedValue)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldMint
                        )
                    }

                    val tierSummary = remember(found.priceLooseEur, found.priceCibEur, found.priceNewEur) {
                        buildList {
                            found.priceLooseEur?.let { add("Loose ${CurrencyFormatUtil.formatEuroWhole(it)}") }
                            found.priceCibEur?.let { add("CIB ${CurrencyFormatUtil.formatEuroWhole(it)}") }
                            found.priceNewEur?.let { add("Neuf ${CurrencyFormatUtil.formatEuroWhole(it)}") }
                        }.joinToString(" • ")
                    }
                    if (tierSummary.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tierSummary,
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Source : ${found.source}",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ManualNotFoundActions(
    barcode: String,
    onAddGameToCollection: (GameItem) -> Unit,
    onAddGameToWishlist: (GameItem) -> Unit,
    onSwitchToPhotoAi: () -> Unit
) {
    // Quick switch to Photo / AI tab
    FilledTonalButton(
        onClick = onSwitchToPhotoAi,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("barcode_switch_photo_ai_btn"),
        shape = RoundedCornerShape(12.dp)
    ) {
        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Prendre la jaquette en photo (IA)", fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }

    Spacer(modifier = Modifier.height(8.dp))

    // Manual Action 1: Add to Collection (barcode pre-filled)
    Button(
        onClick = { onAddGameToCollection(GameItem(barcode = barcode, isWishlist = false)) },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("barcode_add_to_collection_btn"),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = BrandPrimary,
            contentColor = Color.White
        )
    ) {
        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Ajouter à la Collection", fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }

    Spacer(modifier = Modifier.height(8.dp))

    // Manual Action 2: Add to Wishlist (barcode pre-filled)
    Button(
        onClick = { onAddGameToWishlist(GameItem(barcode = barcode, isWishlist = true)) },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("barcode_add_to_wishlist_btn"),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = AmberGold,
            contentColor = Color.Black
        )
    ) {
        Icon(Icons.Default.Bookmark, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Ajouter à la Wishlist", fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun VerdictBadge(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    containerColor: Color = accentColor.copy(alpha = 0.15f),
    tag: String
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        modifier = Modifier.testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
        }
    }
}

@Composable
private fun MatchedGameRow(
    game: GameItem,
    isWishlist: Boolean,
    amberTextColor: Color,
    onOpenDetail: () -> Unit,
    onTransferToCollection: (() -> Unit)?
) {
    val context = LocalContext.current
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
    val maxPrice = remember(game.notes) { game.maxTargetPrice }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(width = 52.dp, height = 70.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(platformColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (coverRequest != null) {
                        AsyncImage(
                            model = coverRequest,
                            contentDescription = "Jaquette ${game.title}",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.SportsEsports,
                            contentDescription = null,
                            tint = platformColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = game.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = platformColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(5.dp)
                        ) {
                            Text(
                                text = game.platform,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = platformColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            color = completenessColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(5.dp)
                        ) {
                            Text(
                                text = game.completeness,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = completenessColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (isWishlist && maxPrice > 0.0) {
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = "Prix max souhaité : ${CurrencyFormatUtil.formatEuro(maxPrice)}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = amberTextColor
                        )
                    } else if (!isWishlist && game.estimatedValue > 0.0) {
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = "Cote estimée : ${CurrencyFormatUtil.formatEuro(game.estimatedValue)}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldMint
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenDetail,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("barcode_open_detail_${game.id}"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Ouvrir la fiche", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                if (onTransferToCollection != null) {
                    Button(
                        onClick = onTransferToCollection,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("barcode_transfer_collection_${game.id}"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandPrimary,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Default.Inventory, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("En Collection", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
