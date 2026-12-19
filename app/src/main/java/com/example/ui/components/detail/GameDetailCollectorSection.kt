package com.example.ui.components.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.EditionType
import com.example.data.model.GameItem
import com.example.data.model.PlayStatus
import com.example.ui.components.ForSaleBadge
import com.example.ui.components.PlayStatusPill
import com.example.ui.components.SoldBadge
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldDarkText
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.LocalIsDarkTheme
import com.example.util.CurrencyFormatUtil
import java.util.Locale

private val LoanAccent = Color(0xFFEA580C)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GameDetailCollectorSection(
    game: GameItem,
    onMarkReturned: (GameItem) -> Unit
) {
    val playStatus = game.resolvedPlayStatus
    val editionType = game.resolvedEditionType
    val hasPhysicalDetails = editionType != EditionType.STANDARD ||
        game.provenance.isNotBlank() ||
        game.storageLocation.isNotBlank() ||
        (!game.isWishlist && playStatus != PlayStatus.NONE)

    val hasLoan = game.isLoaned
    val hasResale = game.isForSaleOrTrade || game.isSold

    if (!hasPhysicalDetails && !hasLoan && !hasResale) return

    val isDark = LocalIsDarkTheme.current
    val loanTextColor = if (isDark) Color(0xFFFB923C) else LoanAccent
    val amberTextColor = if (isDark) AmberGold else AmberGoldDarkText

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("game_detail_collector_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Loan banner with instant "Marquer comme rendu" action
        if (hasLoan) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = LoanAccent.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, LoanAccent.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("detail_loan_card")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = loanTextColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Jeu prêté à ${game.loanedTo}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = loanTextColor
                            )
                            if (game.loanedDate.isNotBlank()) {
                                Text(
                                    text = "Prêté le ${game.loanedDate}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = { onMarkReturned(game) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldMint,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_detail_mark_returned")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Marquer comme rendu",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // 2. Resale / Duplicate card
        if (hasResale) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (game.isSold) {
                    EmeraldMint.copy(alpha = 0.08f)
                } else {
                    AmberGold.copy(alpha = 0.10f)
                },
                border = BorderStroke(
                    1.dp,
                    if (game.isSold) EmeraldMint.copy(alpha = 0.35f) else AmberGold.copy(alpha = 0.40f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("detail_resale_card")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Sell,
                                contentDescription = null,
                                tint = if (game.isSold) EmeraldMint else amberTextColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (game.isSold) "Exemplaire vendu" else "Doublon / Revente",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (game.isSold) SoldBadge() else ForSaleBadge(compact = true)
                    }

                    if (game.isSold) {
                        val soldPrice = game.soldPrice ?: 0.0
                        val realizedGain = soldPrice - game.purchasePrice
                        val realizedPct = if (game.purchasePrice > 0.0) {
                            (realizedGain / game.purchasePrice) * 100.0
                        } else {
                            null
                        }

                        if (game.soldDate.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Vendu le ${game.soldDate}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Prix de vente",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = CurrencyFormatUtil.formatEuro(soldPrice),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = EmeraldMint
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Plus-value réalisée",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val pctSuffix = realizedPct?.let {
                                    String.format(Locale.FRANCE, " (%+.1f %%)", it)
                                } ?: ""
                                Text(
                                    text = CurrencyFormatUtil.formatSignedEuro(realizedGain) + pctSuffix,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (realizedGain >= 0.0) EmeraldMint else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Cet exemplaire est marqué comme disponible à la vente ou à l'échange.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 3. Backlog & Physical metadata (Edition, Provenance, Storage location)
        if (hasPhysicalDetails) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("detail_physical_metadata_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Suivi & Rangement",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!game.isWishlist && playStatus != PlayStatus.NONE) {
                            PlayStatusPill(status = playStatus)
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (editionType != EditionType.STANDARD) {
                            CollectorInfoChip(
                                icon = Icons.Default.Inventory2,
                                label = "Édition : ${editionType.label}"
                            )
                        }
                        if (game.provenance.isNotBlank()) {
                            CollectorInfoChip(
                                icon = Icons.Default.Storefront,
                                label = "Provenance : ${game.provenance}"
                            )
                        }
                        if (game.storageLocation.isNotBlank()) {
                            CollectorInfoChip(
                                icon = Icons.Default.Place,
                                label = "Emplacement : ${game.storageLocation}"
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun CollectorInfoChip(
    icon: ImageVector,
    label: String
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = BrandPrimary,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
