package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GameItem
import com.example.data.model.HardwareItem
import com.example.ui.components.exporting.ExportCsvSection
import com.example.ui.components.exporting.ExportPdfInsuranceSection
import com.example.ui.components.exporting.WishlistShareDialog
import com.example.ui.components.exporting.ZipBackupExportSection
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.EmeraldMint
import com.example.util.CurrencyFormatUtil

enum class ExportScope(val label: String) {
    OWNED("Jeux possédés"),
    WISHLIST("Wishlist"),
    ALL("Tous les jeux")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportCollectionSheet(
    allGames: List<GameItem>,
    allHardware: List<HardwareItem> = emptyList(),
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var exportScope by remember { mutableStateOf(ExportScope.OWNED) }
    var selectedPlatform by remember { mutableStateOf("Toutes") }
    var delimiter by remember { mutableStateOf(',') } // ',' for Google Drive / Sheets, ';' for Excel FR
    var showWishlistShareDialog by remember { mutableStateOf(false) }

    val wishlistGames = remember(allGames) { allGames.filter { it.isWishlist } }
    val ownedCount = allGames.size - wishlistGames.size
    val wishlistCount = wishlistGames.size

    val platforms = remember(allGames) {
        val set = allGames.map { it.platform }.filter { it.isNotBlank() }.distinct().sorted()
        listOf("Toutes") + set
    }

    val filteredGames by remember(allGames, exportScope, selectedPlatform) {
        derivedStateOf {
            allGames.filter { game ->
                val scopeMatch = when (exportScope) {
                    ExportScope.OWNED -> !game.isWishlist
                    ExportScope.WISHLIST -> game.isWishlist
                    ExportScope.ALL -> true
                }
                val platformMatch = selectedPlatform == "Toutes" || game.platform == selectedPlatform
                scopeMatch && platformMatch
            }
        }
    }

    val filteredHardware by remember(allHardware, selectedPlatform) {
        derivedStateOf {
            if (selectedPlatform == "Toutes") {
                allHardware
            } else {
                allHardware.filter { it.platform.equals(selectedPlatform, ignoreCase = true) }
            }
        }
    }

    val totalEstimatedValue by remember(filteredGames) {
        derivedStateOf { filteredGames.sumOf { it.estimatedValue } }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier.testTag("export_collection_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(BrandPrimary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.TableChart,
                            contentDescription = null,
                            tint = BrandPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Exporter la collection",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tableur (.CSV), Assurance (.PDF) & Sauvegarde (.ZIP)",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("export_dialog_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Fermer",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Summary Card
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = BrandPrimary.copy(alpha = 0.08f)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Jeux prêts pour l'export",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${filteredGames.size} jeux",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp,
                            color = BrandPrimary
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Valeur estimée totale",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = CurrencyFormatUtil.formatEuro(totalEstimatedValue),
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = EmeraldMint
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            ExportCsvSection(
                exportScope = exportScope,
                onExportScopeChange = { exportScope = it },
                ownedCount = ownedCount,
                wishlistCount = wishlistCount,
                totalGamesCount = allGames.size,
                platforms = platforms,
                selectedPlatform = selectedPlatform,
                onSelectedPlatformChange = { selectedPlatform = it },
                delimiter = delimiter,
                onToggleDelimiter = { delimiter = if (delimiter == ',') ';' else ',' },
                filteredGames = filteredGames,
                onExportSuccessDismiss = onDismiss
            )

            Spacer(modifier = Modifier.height(22.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.height(18.dp))

            ExportPdfInsuranceSection(
                allGames = allGames,
                allHardware = allHardware,
                selectedPlatform = selectedPlatform
            )

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(14.dp))

            ZipBackupExportSection(
                filteredGames = filteredGames,
                filteredHardware = filteredHardware,
                delimiter = delimiter
            )

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(14.dp))

            // Lightweight Wishlist Sharing Section (Markdown & Standalone HTML)
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(AmberGold.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            tint = AmberGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Partage léger de la Wishlist",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Liste Markdown / messagerie ou page HTML autonome consultable hors ligne",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                FilledTonalButton(
                    onClick = { showWishlistShareDialog = true },
                    enabled = wishlistGames.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("export_share_wishlist_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = AmberGold.copy(alpha = 0.14f),
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        tint = if (wishlistGames.isNotEmpty()) AmberGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (wishlistGames.isEmpty()) {
                            "Partager ma Wishlist (vide)"
                        } else {
                            "Partager ma Wishlist (${wishlistGames.size})"
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showWishlistShareDialog) {
        WishlistShareDialog(
            wishlistGames = wishlistGames,
            onDismiss = { showWishlistShareDialog = false }
        )
    }
}
