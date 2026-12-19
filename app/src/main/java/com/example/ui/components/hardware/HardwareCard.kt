package com.example.ui.components.hardware

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.HardwareCategory
import com.example.data.model.HardwareItem
import com.example.ui.components.getPlatformColor
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldDarkText
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.HardwareTeal
import com.example.ui.theme.HardwareTealLight
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SealedAccent
import com.example.util.CurrencyFormatUtil

fun hardwareCategoryIcon(category: HardwareCategory): ImageVector = when (category) {
    HardwareCategory.CONSOLE -> Icons.Rounded.DevicesOther
    HardwareCategory.CONTROLLER -> Icons.Rounded.SportsEsports
    HardwareCategory.ACCESSORY -> Icons.Rounded.Cable
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HardwareCard(
    item: HardwareItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val category = item.resolvedCategory
    val tealAccent = if (isDark) HardwareTealLight else HardwareTeal
    val amberTextColor = if (isDark) AmberGold else AmberGoldDarkText
    val platformColor = remember(item.platform) {
        if (item.platform.isNotBlank()) getPlatformColor(item.platform) else HardwareTeal
    }
    val stableId = remember(item.id, item.name) { item.id.ifBlank { item.name.hashCode().toString() } }
    val photoRequest = remember(context, item.photoUri) {
        if (item.photoUri.isNotBlank()) {
            ImageRequest.Builder(context)
                .data(item.photoUri)
                .crossfade(true)
                .build()
        } else null
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("hardware_card_$stableId"),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            // Hardware Photo Thumbnail or Category Icon Fallback
            Box(
                modifier = Modifier
                    .size(width = 74.dp, height = 94.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tealAccent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                if (photoRequest != null) {
                    AsyncImage(
                        model = photoRequest,
                        contentDescription = "Photo ${item.name}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(6.dp)
                    ) {
                        Icon(
                            imageVector = hardwareCategoryIcon(category),
                            contentDescription = null,
                            tint = tealAccent,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = category.label,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                // Top row: Category + Platform + Region
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = HardwareTeal.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = category.label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = tealAccent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        if (item.platform.isNotBlank()) {
                            Surface(
                                color = platformColor.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = item.platform,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = platformColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    if (item.region.isNotBlank()) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = item.region,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Hardware Name
                Text(
                    text = item.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Variant or Limited Edition Subtitle
                val subtitle = buildList {
                    if (item.variant.isNotBlank()) add(item.variant)
                    if (item.isLimitedEdition && item.limitedEditionName.isNotBlank()) add(item.limitedEditionName)
                }.joinToString(" • ")

                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Discreet Hardware Badges (Boîte, Édition limitée, Moddé)
                val hasBadges = item.hasBox || item.isLimitedEdition || item.isModded
                if (hasBadges) {
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (item.hasBox) {
                            HardwareBadgePill(
                                icon = Icons.Rounded.Inventory2,
                                label = "Boîte",
                                tint = EmeraldMint
                            )
                        }
                        if (item.isLimitedEdition) {
                            HardwareBadgePill(
                                icon = Icons.Rounded.AutoAwesome,
                                label = "Édition limitée",
                                tint = amberTextColor,
                                bgColor = AmberGold.copy(alpha = 0.16f)
                            )
                        }
                        if (item.isModded) {
                            HardwareBadgePill(
                                icon = Icons.Rounded.Build,
                                label = "Moddé",
                                tint = if (isDark) SealedAccent else BrandPrimary,
                                bgColor = SealedAccent.copy(alpha = 0.15f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Financials Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "Cote estimée",
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val estVal = item.estimatedValue
                        Text(
                            text = if (estVal != null && estVal > 0.0) {
                                CurrencyFormatUtil.formatEuro(estVal)
                            } else {
                                "Non coté"
                            },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = EmeraldMint
                        )
                    }

                    val purchaseVal = item.purchasePrice
                    if (purchaseVal != null && purchaseVal > 0.0) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Prix payé",
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = CurrencyFormatUtil.formatEuro(purchaseVal),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    } else if (item.condition.isNotBlank()) {
                        Text(
                            text = item.condition,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HardwareBadgePill(
    icon: ImageVector,
    label: String,
    tint: Color,
    bgColor: Color = tint.copy(alpha = 0.14f)
) {
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(5.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(11.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = tint,
                maxLines = 1
            )
        }
    }
}
