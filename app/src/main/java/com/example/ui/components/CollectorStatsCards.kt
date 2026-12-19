package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PlayStatus
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldDarkText
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.HardwareTeal
import com.example.ui.theme.HardwareTealLight
import com.example.ui.theme.LocalIsDarkTheme
import com.example.util.CollectionStatsSummary
import com.example.util.CombinedWealthSummary
import com.example.util.CurrencyFormatUtil
import com.example.util.HardwareStatsSummary
import java.util.Locale

@Composable
fun SalesRealizedGainCard(
    summary: CollectionStatsSummary,
    modifier: Modifier = Modifier
) {
    if (!summary.hasSalesOrTradeActivity) return

    val isDark = LocalIsDarkTheme.current
    val amberTextColor = if (isDark) AmberGold else AmberGoldDarkText
    val gainPositive = summary.realizedNetGain >= 0.0
    val gainColor = if (gainPositive) EmeraldMint else MaterialTheme.colorScheme.error

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_sales_realized_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(EmeraldMint.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sell,
                            contentDescription = null,
                            tint = EmeraldMint,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Ventes & Plus-value réalisée",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Hors valorisation de la collection active",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (summary.soldGames.isNotEmpty()) {
                    val count = summary.soldGames.size
                    Surface(
                        color = EmeraldMint.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "$count jeu${if (count > 1) "x" else ""} vendu${if (count > 1) "s" else ""}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldMint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (summary.forSaleGames.isNotEmpty()) {
                    val count = summary.forSaleGames.size
                    Surface(
                        color = AmberGold.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "$count à vendre / échanger",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = amberTextColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (summary.soldGames.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "Plus-value nette réalisée",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = CurrencyFormatUtil.formatSignedEuro(summary.realizedNetGain),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            color = gainColor
                        )
                    }

                    if (summary.totalSoldPurchaseCost > 0.0) {
                        Surface(
                            color = gainColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = String.format(
                                    Locale.FRANCE,
                                    if (summary.realizedGainPercent >= 0.0) "+%.1f %%" else "%.1f %%",
                                    summary.realizedGainPercent
                                ),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = gainColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Total encaissé",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = CurrencyFormatUtil.formatEuro(summary.totalSalesProceeds),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Coût d'achat initial",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = CurrencyFormatUtil.formatEuro(summary.totalSoldPurchaseCost),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Aucun jeu vendu pour l'instant. Les montants et la plus-value réalisée apparaîtront ici dès qu'un exemplaire passera en statut « Vendu ».",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun BacklogProgressCard(
    summary: CollectionStatsSummary,
    modifier: Modifier = Modifier
) {
    val activeTotal = summary.activeCollectionGames.size
    val trackedTotal = summary.backlogCounts.values.sum()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_backlog_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.TrackChanges,
                        contentDescription = null,
                        tint = BrandPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Progression du Backlog",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (activeTotal > 0) {
                    Text(
                        text = "$trackedTotal / $activeTotal suivis",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (trackedTotal == 0) {
                Text(
                    text = "Attribuez un statut de progression (À faire, En cours, Terminé, 100 %...) sur vos fiches de jeux pour suivre l'avancement de votre backlog.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val maxBucket = (summary.backlogCounts.values.maxOrNull() ?: 1).coerceAtLeast(1)
                PlayStatus.filterOptions().forEach { statusOption ->
                    val count = summary.backlogCounts[statusOption] ?: 0
                    val progress = count.toFloat() / maxBucket.toFloat()
                    val percent = if (activeTotal > 0) (count.toDouble() / activeTotal * 100.0) else 0.0
                    val color = getPlayStatusColor(statusOption)

                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = statusOption.label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = String.format(Locale.FRANCE, "%d (%.0f %%)", count, percent),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (count > 0) color else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = color,
                            trackColor = color.copy(alpha = 0.14f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HardwareWealthCard(
    hardwareStats: HardwareStatsSummary,
    combinedWealth: CombinedWealthSummary,
    modifier: Modifier = Modifier
) {
    if (!hardwareStats.hasHardware) return

    val isDark = LocalIsDarkTheme.current
    val tealAccent = if (isDark) HardwareTealLight else HardwareTeal

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_hardware_wealth_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(HardwareTeal.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DevicesOther,
                        contentDescription = null,
                        tint = tealAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Patrimoine Matériel",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val breakdown = buildList {
                        if (hardwareStats.consolesCount > 0) add("${hardwareStats.consolesCount} console${if (hardwareStats.consolesCount > 1) "s" else ""}")
                        if (hardwareStats.controllersCount > 0) add("${hardwareStats.controllersCount} manette${if (hardwareStats.controllersCount > 1) "s" else ""}")
                        if (hardwareStats.accessoriesCount > 0) add("${hardwareStats.accessoriesCount} accessoire${if (hardwareStats.accessoriesCount > 1) "s" else ""}")
                    }.joinToString(" • ")
                    Text(
                        text = breakdown,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Investi matériel", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = CurrencyFormatUtil.formatEuro(hardwareStats.totalInvested),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text("Cote matériel", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = CurrencyFormatUtil.formatEuro(hardwareStats.totalEstimatedValue),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = tealAccent
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = HardwareTeal.copy(alpha = 0.10f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Valeur patrimoniale globale",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Jeux + Matériel (investi : ${CurrencyFormatUtil.formatEuro(combinedWealth.globalInvested)})",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = CurrencyFormatUtil.formatEuro(combinedWealth.globalEstimatedValue),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = EmeraldMint
                    )
                }
            }
        }
    }
}

