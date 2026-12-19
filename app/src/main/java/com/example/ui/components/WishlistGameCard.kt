package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.GameItem
import com.example.data.model.maxTargetPrice
import com.example.data.model.priceAlert
import com.example.ui.theme.AmberDashedBorderLight
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldDarkText
import com.example.ui.theme.AmberSoftBgLight
import com.example.ui.theme.AmberUnsetTextLight
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.DealTealDarkText
import com.example.ui.theme.DealTealLightText
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.LocalIsDarkTheme
import com.example.util.MarketplaceSearchUrlBuilder
import com.example.util.buildEbaySearchUrl
import com.example.util.buildEbaySoldListingsUrl
import com.example.util.buildLeboncoinSearchUrl
import com.example.util.buildVintedSearchUrl
import java.util.Locale
import kotlin.math.roundToInt

private val VintedAccentLight = Color(0xFF007782)
private val VintedAccentDark = Color(0xFF38D1DD)
private val LeboncoinAccentLight = Color(0xFFD45200)
private val LeboncoinAccentDark = Color(0xFFFF934F)
private val EbayAccentLight = Color(0xFF3665F3)
private val EbayAccentDark = Color(0xFF7CA3FF)
private val EbaySoldAccentLight = Color(0xFF0E7A5F)
private val EbaySoldAccentDark = Color(0xFF4ADEA8)

/**
 * Dedicated Wishlist card displaying:
 * - Cover art, console badge, completeness, estimated value reference
 * - Clear target max price box ("Prix max souhaité : XX,XX €") with 1-tap pencil quick-edit
 * - Two side-by-side direct pre-filtered search buttons (Vinted & eBay) isolated from card detail click
 */
@Composable
fun WishlistGameCard(
    game: GameItem,
    onClick: () -> Unit,
    onToggleWishlist: () -> Unit,
    onEditMaxPrice: () -> Unit,
    onEditCover: () -> Unit = onClick,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val platformColor = remember(game.platform) { getPlatformColor(game.platform) }
    val completenessColor = remember(game.completeness) { getCompletenessColor(game.completeness) }
    val stableId = remember(game.id, game.title) { game.id.ifBlank { game.title.hashCode().toString() } }
    val alert = remember(game.notes) { game.priceAlert }
    val maxPrice = alert.maxTargetPrice
    val deal = alert.deal

    val coverRequest = remember(context, game.coverUrl) {
        if (game.coverUrl.isNotBlank()) {
            ImageRequest.Builder(context)
                .data(game.coverUrl)
                .crossfade(true)
                .build()
        } else null
    }

    val amberTextColor = if (isDark) AmberGold else AmberGoldDarkText
    val unsetAmberBg = if (isDark) AmberGold.copy(alpha = 0.08f) else AmberSoftBgLight.copy(alpha = 0.72f)
    val unsetAmberBorder = if (isDark) AmberGold.copy(alpha = 0.65f) else AmberDashedBorderLight
    val unsetAmberText = if (isDark) AmberGold else AmberUnsetTextLight
    val dealTextColor = if (isDark) DealTealDarkText else DealTealLightText

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("wishlist_game_card_$stableId"),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top clickable game details section (opens game detail sheet)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onClick)
                    .padding(12.dp)
            ) {
                // Interactive Cover Thumbnail (direct access to cover edit / crop tool)
                Box(
                    modifier = Modifier
                        .size(width = 72.dp, height = 96.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(platformColor.copy(alpha = 0.18f))
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "Modifier ou recadrer la jaquette de ${game.title}",
                            onClick = onEditCover
                        )
                        .testTag("wishlist_cover_edit_$stableId"),
                    contentAlignment = Alignment.Center
                ) {
                    if (coverRequest != null) {
                        AsyncImage(
                            model = coverRequest,
                            contentDescription = "Jaquette ${game.title}, appuyer pour modifier ou recadrer",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SportsEsports,
                                contentDescription = null,
                                tint = platformColor,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = game.format.take(8),
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Subtle quick-edit cover affordance badge
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.62f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Crop,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier
                                .padding(3.dp)
                                .size(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    // Console Badge + Region + Wishlist toggle
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = platformColor.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = game.platform,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = platformColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (game.region.isNotBlank()) {
                                Text(
                                    text = game.region,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 4.dp)
                                )
                            }
                            IconButton(
                                onClick = onToggleWishlist,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("toggle_wishlist_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bookmark,
                                    contentDescription = "Retirer de la wishlist",
                                    tint = AmberGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Title
                    Text(
                        text = game.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Completeness + Year + Estimated Value reference
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 3.dp)
                    ) {
                        Surface(
                            color = completenessColor.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = game.completeness,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = completenessColor,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }

                        if (game.estimatedValue > 0.0) {
                            Text(
                                text = " • Cote : ${String.format(Locale.FRANCE, "%.2f €", game.estimatedValue)}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else if (game.releaseYear > 0) {
                            Text(
                                text = " • ${game.releaseYear}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Target Max Price box with distinct visual affordance (dashed amber when unset, solid amber when set)
                    val isPriceDefined = maxPrice > 0.0
                    val priceBoxModifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 38.dp)
                        .then(
                            if (!isPriceDefined) {
                                Modifier.drawWithContent {
                                    drawContent()
                                    val strokePx = 1.25.dp.toPx()
                                    val half = strokePx / 2f
                                    drawRoundRect(
                                        color = unsetAmberBorder,
                                        topLeft = Offset(half, half),
                                        size = Size(size.width - strokePx, size.height - strokePx),
                                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                                        style = Stroke(
                                            width = strokePx,
                                            pathEffect = PathEffect.dashPathEffect(
                                                floatArrayOf(5.dp.toPx(), 3.5.dp.toPx()),
                                                0f
                                            )
                                        )
                                    )
                                }
                            } else {
                                Modifier
                            }
                        )
                        .testTag("wishlist_edit_price_$stableId")

                    Surface(
                        onClick = onEditMaxPrice,
                        shape = RoundedCornerShape(10.dp),
                        color = if (isPriceDefined) {
                            if (isDark) AmberGold.copy(alpha = 0.14f) else AmberSoftBgLight
                        } else {
                            unsetAmberBg
                        },
                        border = if (isPriceDefined) {
                            BorderStroke(1.dp, AmberGold.copy(alpha = if (isDark) 0.42f else 0.35f))
                        } else {
                            null
                        },
                        modifier = priceBoxModifier
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                if (isPriceDefined) {
                                    Text(
                                        text = "Prix max souhaité : ${String.format(Locale.FRANCE, "%.2f €", maxPrice)}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = amberTextColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    Text(
                                        text = "Définir un prix max souhaité",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = unsetAmberText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Modifier le prix max souhaité",
                                tint = if (isPriceDefined) amberTextColor else unsetAmberText,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    // Optional detected deal indicator
                    if (deal != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = Color(0xFF09B1BA).copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "🔥 Offre détectée : ${String.format(Locale.FRANCE, "%.2f €", deal.price)} (${deal.platform})",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = dealTextColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // Bottom direct marketplace search buttons (completely isolated from card click)
            MarketplaceQuickSearchRow(
                game = game,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            )
        }
    }
}

/**
 * Reusable 2x2 grid of smart pre-filtered marketplace search buttons:
 * Row 1: Vinted | Leboncoin
 * Row 2: eBay | eBay Vendus
 */
@Composable
fun MarketplaceQuickSearchRow(
    game: GameItem,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val maxPrice = game.maxTargetPrice
    val priceBadge = remember(maxPrice) { MarketplaceSearchUrlBuilder.formatCompactEuro(maxPrice) }

    val vintedLabel = if (priceBadge.isNotEmpty()) "Vinted (≤ $priceBadge)" else "Vinted"
    val leboncoinLabel = if (priceBadge.isNotEmpty()) "Leboncoin (≤ $priceBadge)" else "Leboncoin"
    val ebayLabel = if (priceBadge.isNotEmpty()) "eBay (≤ $priceBadge)" else "eBay"
    val ebaySoldLabel = "eBay Vendus"

    val vintedColor = if (isDark) VintedAccentDark else VintedAccentLight
    val leboncoinColor = if (isDark) LeboncoinAccentDark else LeboncoinAccentLight
    val ebayColor = if (isDark) EbayAccentDark else EbayAccentLight
    val ebaySoldColor = if (isDark) EbaySoldAccentDark else EbaySoldAccentLight
    val containerAlpha = if (isDark) 0.16f else 0.08f
    val stableId = remember(game.id, game.title) { game.id.ifBlank { game.title.hashCode().toString() } }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MarketplaceSearchButton(
                label = vintedLabel,
                accentColor = vintedColor,
                containerAlpha = containerAlpha,
                contentDescription = "Rechercher ${game.title} sur Vinted",
                onClick = {
                    openExternalUrl(context, game.buildVintedSearchUrl(), "Vinted")
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("btn_vinted_search_$stableId")
            )

            MarketplaceSearchButton(
                label = leboncoinLabel,
                accentColor = leboncoinColor,
                containerAlpha = containerAlpha,
                contentDescription = "Rechercher ${game.title} sur Leboncoin",
                onClick = {
                    openExternalUrl(context, game.buildLeboncoinSearchUrl(), "Leboncoin")
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("btn_leboncoin_search_$stableId")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MarketplaceSearchButton(
                label = ebayLabel,
                accentColor = ebayColor,
                containerAlpha = containerAlpha,
                contentDescription = "Rechercher ${game.title} sur eBay",
                onClick = {
                    openExternalUrl(context, game.buildEbaySearchUrl(), "eBay")
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("btn_ebay_search_$stableId")
            )

            MarketplaceSearchButton(
                label = ebaySoldLabel,
                accentColor = ebaySoldColor,
                containerAlpha = containerAlpha,
                contentDescription = "Voir les ventes réussies de ${game.title} sur eBay",
                onClick = {
                    openExternalUrl(context, game.buildEbaySoldListingsUrl(), "eBay Vendus")
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("btn_ebay_sold_search_$stableId")
            )
        }
    }
}

@Composable
private fun MarketplaceSearchButton(
    label: String,
    accentColor: Color,
    containerAlpha: Float,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = accentColor.copy(alpha = containerAlpha),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f)),
        modifier = modifier
            .heightIn(min = 48.dp)
            .semantics {
                this.contentDescription = contentDescription
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

/**
 * Quick inline dialog for editing a Wishlist game's maximum target price (and optional alert switch).
 */
@Composable
fun WishlistMaxPriceDialog(
    game: GameItem,
    onDismiss: () -> Unit,
    onSave: (newMaxPrice: Double, alertEnabled: Boolean) -> Unit
) {
    val existingAlert = remember(game) { game.priceAlert }
    var priceText by remember(game) {
        mutableStateOf(
            if (existingAlert.maxTargetPrice > 0.0) {
                MarketplaceSearchUrlBuilder.formatPriceParam(existingAlert.maxTargetPrice)
            } else {
                ""
            }
        )
    }
    var alertEnabled by remember(game) { mutableStateOf(existingAlert.isEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("wishlist_max_price_dialog"),
        title = {
            Column {
                Text(
                    text = "Prix max souhaité",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${game.title} (${game.platform})",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (game.estimatedValue > 0.0) {
                    Text(
                        text = "Cote estimée actuelle : ${String.format(Locale.FRANCE, "%.2f €", game.estimatedValue)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = EmeraldMint
                    )
                }

                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Budget maximum (€)") },
                    placeholder = { Text("Ex: 25") },
                    suffix = { Text("€", fontWeight = FontWeight.Bold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wishlist_quick_price_input")
                )

                // Quick helper chips
                if (game.estimatedValue >= 5.0) {
                    val dealTarget = (game.estimatedValue * 0.80).roundToInt().coerceAtLeast(1)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            onClick = { priceText = dealTarget.toString() },
                            shape = RoundedCornerShape(8.dp),
                            color = BrandPrimary.copy(alpha = 0.12f),
                            modifier = Modifier.testTag("wishlist_quick_fill_minus20")
                        ) {
                            Text(
                                text = "-20% cote ($dealTarget €)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BrandPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        if (priceText.isNotBlank()) {
                            Surface(
                                onClick = { priceText = "" },
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "Sans limite",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Alerte quotidienne",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Notifier si une annonce passe sous ce prix",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = alertEnabled,
                        onCheckedChange = { alertEnabled = it },
                        modifier = Modifier.testTag("wishlist_quick_alert_switch")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = priceText.trim()
                        .replace(',', '.')
                        .replace(" ", "")
                        .toDoubleOrNull()
                        ?.coerceAtLeast(0.0) ?: 0.0
                    onSave(parsed, alertEnabled && parsed > 0.0)
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary, contentColor = Color.White),
                modifier = Modifier.testTag("wishlist_quick_price_save")
            ) {
                Text("Enregistrer", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("wishlist_quick_price_cancel")
            ) {
                Text("Annuler")
            }
        }
    )
}

private fun openExternalUrl(context: Context, url: String, marketplaceName: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(
            context,
            "Impossible d'ouvrir $marketplaceName sur cet appareil.",
            Toast.LENGTH_SHORT
        ).show()
    }
}
