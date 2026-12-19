package com.example.ui.components.detail

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.example.data.model.GameItem
import com.example.data.model.PriceAlert
import com.example.ui.components.MarketplaceQuickSearchRow
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldDarkText
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.DealTealDarkSubtext
import com.example.ui.theme.DealTealDarkText
import com.example.ui.theme.DealTealLightSubtext
import com.example.ui.theme.DealTealLightText
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.LocalIsDarkTheme
import java.util.Locale

@Composable
internal fun GameDetailWishlistAlertSection(
    game: GameItem,
    parsedAlert: PriceAlert?,
    cleanNotesText: String,
    onEditMaxPrice: () -> Unit,
    onToggleWishlist: (GameItem) -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val amberBadgeTextColor = if (isDark) AmberGold else AmberGoldDarkText
    val dealPrimaryTextColor = if (isDark) DealTealDarkText else DealTealLightText
    val dealSecondaryTextColor = if (isDark) DealTealDarkSubtext else DealTealLightSubtext

    if (parsedAlert != null) {
        val maxTarget = parsedAlert.maxTargetPrice
        val alertEnabled = parsedAlert.isEnabled && maxTarget > 0.0
        val deal = parsedAlert.deal

        Spacer(modifier = Modifier.height(14.dp))
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("detail_price_alert_card"),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = AmberGold.copy(alpha = 0.08f)),
            border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.3f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = AmberGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Recherche & Prix (Vinted, Leboncoin, eBay)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (alertEnabled) "Alerte active • Vérification 1x par jour" else "Surveillance désactivée",
                                fontSize = 11.sp,
                                color = if (alertEnabled) EmeraldMint else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (alertEnabled) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }

                    if (maxTarget > 0.0) {
                        Surface(
                            color = AmberGold.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "🎯 Max : ${String.format(Locale.FRANCE, "%.2f", maxTarget)} €",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = amberBadgeTextColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (deal != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF09B1BA).copy(alpha = 0.15f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "🔥 Offre détectée sur ${deal.platform}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = dealPrimaryTextColor
                                )
                                Text(
                                    text = "${String.format(Locale.FRANCE, "%.2f", deal.price)} €",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    color = dealPrimaryTextColor
                                )
                            }
                            if (maxTarget > 0.0 && maxTarget > deal.price) {
                                Text(
                                    text = "Économie de ${String.format(Locale.FRANCE, "%.2f", maxTarget - deal.price)} € par rapport à votre prix max !",
                                    fontSize = 11.sp,
                                    color = dealSecondaryTextColor
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = {
                                    if (deal.url.startsWith("https://", ignoreCase = true) || deal.url.startsWith("http://", ignoreCase = true)) {
                                        try {
                                            val intent = Intent(Intent.ACTION_VIEW, deal.url.toUri()).apply {
                                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                            }
                                            context.startActivity(intent)
                                        } catch (_: Exception) {
                                            Toast.makeText(context, "Impossible d'ouvrir l'annonce.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF09B1BA))
                            ) {
                                Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Voir l'annonce sur ${deal.platform}", fontSize = 12.sp, color = Color.White)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                MarketplaceQuickSearchRow(
                    game = game,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onEditMaxPrice,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detail_edit_max_price_button"),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (maxTarget > 0.0) "Modifier le prix max souhaité" else "Fixer un prix max souhaité",
                        fontSize = 12.sp
                    )
                }
            }
        }
    }

    if (game.purchaseDate.isNotBlank()) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Date d'achat : ${game.purchaseDate}",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    if (game.barcode.isNotBlank()) {
        Text(
            text = "Code-barres / Référence : ${game.barcode}",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    if (cleanNotesText.isNotBlank()) {
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Notes & Emplacement",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = cleanNotesText,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(12.dp)
            )
        }
    }

    if (game.isWishlist) {
        Spacer(modifier = Modifier.height(24.dp))

        // Action: Transfer from wishlist to collection
        Button(
            onClick = { onToggleWishlist(game) },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("detail_transfer_to_collection_button"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = BrandPrimary
            )
        ) {
            Icon(
                imageVector = Icons.Default.Inventory,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Transférer dans ma Collection",
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
internal fun GameDetailDeleteConfirmDialog(
    game: GameItem,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Supprimer ce jeu ?") },
        text = { Text("Êtes-vous sûr de vouloir retirer \"${game.title}\" de votre ${if (game.isWishlist) "wishlist" else "collection"} ? Cette action est irréversible.") },
        confirmButton = {
            TextButton(onClick = onConfirmDelete) {
                Text("Supprimer", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}
