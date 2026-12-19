package com.example.ui.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.rounded.Euro
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CollectionValuationSnapshot
import com.example.data.model.GameItem
import com.example.data.model.HardwareItem
import com.example.data.pricecharting.PriceChartingPreferenceManager
import com.example.ui.components.BacklogProgressCard
import com.example.ui.components.HardwareWealthCard
import com.example.ui.components.SalesRealizedGainCard
import com.example.ui.components.ValuationHistoryChart
import com.example.ui.components.getCompletenessColor
import com.example.ui.components.getPlatformColor
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.EmeraldMint
import com.example.util.CollectionAnalyticsUtil
import com.example.util.CurrencyFormatUtil
import com.example.util.HardwareAnalyticsUtil
import java.util.Locale

@Composable
fun StatsTab(
    allGames: List<GameItem>,
    allHardware: List<HardwareItem> = emptyList(),
    valuationSnapshots: List<CollectionValuationSnapshot> = emptyList(),
    isPriceUpdating: Boolean = false,
    onRefreshPrices: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lastUpdateFormatted = remember(isPriceUpdating) {
        PriceChartingPreferenceManager.getLastUpdateFormatted(context)
    }
    val lastCount = remember(isPriceUpdating) {
        PriceChartingPreferenceManager.getLastUpdatedGamesCount(context)
    }
    val lastDiff = remember(isPriceUpdating) {
        PriceChartingPreferenceManager.getLastUpdateValueDifference(context)
    }

    val statsSummary = remember(allGames) { CollectionAnalyticsUtil.computeStatsSummary(allGames) }
    val hardwareStats = remember(allHardware) { HardwareAnalyticsUtil.computeHardwareStats(allHardware) }
    val combinedWealth = remember(allGames, allHardware) {
        HardwareAnalyticsUtil.computeCombinedWealth(allGames, allHardware)
    }
    val collectionGames = statsSummary.activeCollectionGames
    val wishlistGames = statsSummary.wishlistGames

    val totalEstValue = statsSummary.totalEstimatedValue
    val totalInvested = statsSummary.totalInvested
    val netGain = statsSummary.theoreticalNetGain
    val gainPercent = statsSummary.theoreticalGainPercent
    val wishVal = statsSummary.wishlistEstimatedBudget

    val platformCounts = remember(collectionGames) {
        collectionGames
            .groupBy { it.platform }
            .mapValues { it.value.size }
            .toList()
            .sortedByDescending { it.second }
    }

    val completenessCounts = remember(collectionGames) {
        collectionGames
            .groupBy { it.completeness }
            .mapValues { it.value.size }
            .toList()
            .sortedByDescending { it.second }
    }

    val topValuable = remember(collectionGames) {
        collectionGames
            .sortedByDescending { it.estimatedValue }
            .take(5)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section: Global Financial Dashboard
        item(key = "financial") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldMint.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Euro,
                                    contentDescription = null,
                                    tint = EmeraldMint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Valeur de la Collection",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }

                        Surface(
                            color = BrandPrimary.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "PriceCharting.com",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = CurrencyFormatUtil.formatEuro(totalEstValue),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        color = EmeraldMint
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Total Investi", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(CurrencyFormatUtil.formatEuro(totalInvested), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }

                        Column {
                            Text("Plus-value estimée", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = CurrencyFormatUtil.formatSignedEuro(netGain),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (netGain >= 0) EmeraldMint else MaterialTheme.colorScheme.error
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text("Rendement", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = String.format(Locale.FRANCE, if (gainPercent >= 0) "+%.1f %%" else "%.1f %%", gainPercent),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (gainPercent >= 0) EmeraldMint else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // Section: Hardware Patrimony & Combined Wealth (shown when >= 1 hardware item exists)
        if (hardwareStats.hasHardware) {
            item(key = "hardware_wealth") {
                HardwareWealthCard(
                    hardwareStats = hardwareStats,
                    combinedWealth = combinedWealth
                )
            }
        }

        // Section: Sales & Realized Net Gain (shown when >= 1 game is sold or listed for sale/trade)
        if (statsSummary.hasSalesOrTradeActivity) {
            item(key = "sales_realized") {
                SalesRealizedGainCard(summary = statsSummary)
            }
        }

        // Section: Valuation Evolution Over Time (Native Compose Canvas)
        item(key = "valuation_history") {
            ValuationHistoryChart(snapshots = valuationSnapshots)
        }

        // Section: PriceCharting Monthly Valuation Update
        item(key = "pricecharting") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(BrandPrimary.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Sync,
                                    contentDescription = null,
                                    tint = BrandPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Actualisation des Cotes",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = "Source : PriceCharting.com",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            color = EmeraldMint.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "1x / mois",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldMint,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Dernière actualisation : $lastUpdateFormatted",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (lastCount > 0) {
                        val diffFormatted = CurrencyFormatUtil.formatSignedEuro(lastDiff)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$lastCount jeu(x) mis à jour lors de la dernière passe ($diffFormatted)",
                            fontSize = 11.sp,
                            color = if (lastDiff >= 0) EmeraldMint else MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = onRefreshPrices,
                        enabled = !isPriceUpdating && collectionGames.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("refresh_pricecharting_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandPrimary
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        if (isPriceUpdating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Actualisation PriceCharting...")
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Actualiser maintenant (PriceCharting)")
                        }
                    }
                }
            }
        }

        // Section: Overview Cards (Collection vs Wishlist)
        item(key = "overview") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.SportsEsports, contentDescription = null, tint = BrandPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Collection", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("${collectionGames.size}", fontSize = 24.sp, fontWeight = FontWeight.Black, color = BrandPrimary)
                        val loanedHint = if (statsSummary.loanedGamesCount > 0) {
                            "jeux possédés • ${statsSummary.loanedGamesCount} prêté${if (statsSummary.loanedGamesCount > 1) "s" else ""}"
                        } else {
                            "jeux possédés"
                        }
                        Text(loanedHint, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Bookmark, contentDescription = null, tint = AmberGold, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Wishlist", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("${wishlistGames.size}", fontSize = 24.sp, fontWeight = FontWeight.Black, color = AmberGold)
                        Text("budget : ${CurrencyFormatUtil.formatEuroWhole(wishVal)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Section: Platform Distribution
        item(key = "platforms") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Répartition par Console / Plateforme",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    if (platformCounts.isEmpty()) {
                        Text("Aucune donnée disponible", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        val maxCount = platformCounts.firstOrNull()?.second ?: 1
                        platformCounts.forEach { (platform, count) ->
                            val progress = count.toFloat() / maxCount.toFloat()
                            val color = remember(platform) { getPlatformColor(platform) }

                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(platform, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Text("$count jeu${if (count > 1) "x" else ""}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = color,
                                    trackColor = color.copy(alpha = 0.15f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section: Completeness Breakdown (CIB vs Loose vs Sealed)
        item(key = "completeness") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Complétude Physique",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    if (completenessCounts.isEmpty()) {
                        Text("Aucune donnée", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        completenessCounts.forEach { (comp, count) ->
                            val percent = if (collectionGames.isNotEmpty()) (count.toDouble() / collectionGames.size * 100) else 0.0
                            val color = remember(comp) { getCompletenessColor(comp) }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(comp, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                }

                                Text(
                                    text = String.format(Locale.FRANCE, "%d (%.0f %%)", count, percent),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section: Backlog Breakdown
        item(key = "backlog") {
            BacklogProgressCard(summary = statsSummary)
        }

        // Section: Top 5 Most Valuable Games
        item(key = "top_valuable") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = AmberGold, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Top Pièces Rares & Cotes Élevées",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    if (topValuable.isEmpty()) {
                        Text("Ajoutez des jeux avec leur cote estimée pour voir votre classement.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        topValuable.forEachIndexed { index, game ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    color = if (index == 0) AmberGold.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${index + 1}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black,
                                            color = if (index == 0) AmberGold else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = game.title,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${game.platform} • ${game.completeness}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Text(
                                    text = CurrencyFormatUtil.formatEuro(game.estimatedValue),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 14.sp,
                                    color = EmeraldMint,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
