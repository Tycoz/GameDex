package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.GameItem
import com.example.data.model.PlayStatus
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.EmeraldMint
import com.example.util.CurrencyFormatUtil

/**
 * Clean cover-art showcase card for the Collection Grid View (Mosaic).
 * Highlights the game cover, pastel console badge, aligned 2-line title,
 * completeness pill, and green estimated value.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GameGridCard(
    game: GameItem,
    onClick: () -> Unit,
    onToggleWishlist: () -> Unit,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onSelectToggle: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val platformColor = remember(game.platform) { getPlatformColor(game.platform) }
    val completenessColor = remember(game.completeness) { getCompletenessColor(game.completeness) }
    val stableId = remember(game.id, game.title) { game.id.ifBlank { game.title.hashCode().toString() } }

    val coverRequest = remember(context, game.coverUrl) {
        if (game.coverUrl.isNotBlank()) {
            ImageRequest.Builder(context)
                .data(game.coverUrl)
                .crossfade(true)
                .build()
        } else null
    }

    val completenessShort = remember(game.completeness) {
        when {
            game.completeness.contains("Boîte sans notice", ignoreCase = true) -> "Boîte"
            game.completeness.contains("Neuf scellé", ignoreCase = true) -> "Scellé"
            else -> game.completeness
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = {
                    if (isSelectionMode) onSelectToggle() else onClick()
                },
                onLongClick = onSelectToggle
            )
            .testTag("game_grid_card_$stableId"),
        shape = RoundedCornerShape(16.dp),
        border = if (isSelected) {
            BorderStroke(2.dp, BrandPrimary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        },
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) BrandPrimary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Prominent vertical cover art frame
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 8.dp, top = 8.dp)
                    .aspectRatio(0.76f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(platformColor.copy(alpha = 0.14f)),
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
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SportsEsports,
                            contentDescription = null,
                            tint = platformColor,
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = game.format.take(12),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Discreet top-left collector status badge (Loaned / For Sale / Sold)
                if (!game.isWishlist && (game.isLoaned || game.isForSaleOrTrade || game.isSold)) {
                    val overlayBg = when {
                        game.isLoaned -> Color(0xFFEA580C).copy(alpha = 0.90f)
                        game.isForSaleOrTrade -> Color(0xFFD97706).copy(alpha = 0.92f)
                        else -> Color(0xFF334155).copy(alpha = 0.90f)
                    }
                    val overlayText = when {
                        game.isLoaned -> "Prêté"
                        game.isForSaleOrTrade -> "À vendre"
                        else -> "Vendu"
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = overlayBg,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            if (game.isLoaned) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                            } else if (game.isForSaleOrTrade) {
                                Icon(
                                    imageVector = Icons.Default.Sell,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(10.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                            }
                            Text(
                                text = overlayText,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Discreet top-right selection checkbox or wishlist toggle
                if (isSelectionMode) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { onSelectToggle() },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = BrandPrimary,
                                    checkmarkColor = Color.White
                                ),
                                modifier = Modifier
                                    .size(24.dp)
                                    .testTag("checkbox_grid_game_$stableId")
                            )
                        }
                    }
                } else {
                    Surface(
                        onClick = onToggleWishlist,
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.42f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(30.dp)
                            .semantics {
                                contentDescription = if (game.isWishlist) "Retirer de la wishlist" else "Ajouter à la wishlist"
                            }
                            .testTag("grid_toggle_wishlist_$stableId")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (game.isWishlist) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = null,
                                tint = if (game.isWishlist) AmberGold else Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Card details body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 9.dp)
            ) {
                // Pastel Console Badge + optional compact PlayStatus pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = platformColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Text(
                            text = game.platform,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = platformColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    val playStatus = game.resolvedPlayStatus
                    if (!game.isWishlist && playStatus != PlayStatus.NONE) {
                        Spacer(modifier = Modifier.width(4.dp))
                        PlayStatusPill(status = playStatus, compact = true)
                    }
                }

                Spacer(modifier = Modifier.height(5.dp))

                // Aligned 2-line bold title
                Text(
                    text = game.title,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Bottom row: Completeness badge (left) & Estimated / Sold value in green (right)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = completenessColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(5.dp)
                    ) {
                        Text(
                            text = completenessShort,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = completenessColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    val displayedValue = if (game.isSold) {
                        game.soldPrice?.let { CurrencyFormatUtil.formatEuro(it) } ?: "Vendu"
                    } else if (game.estimatedValue > 0.0) {
                        CurrencyFormatUtil.formatEuro(game.estimatedValue)
                    } else {
                        "—"
                    }

                    Text(
                        text = displayedValue,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = EmeraldMint,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
