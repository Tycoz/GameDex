package com.example.ui.components.form

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PlayStatus
import com.example.data.model.SaleStatus
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.EmeraldMint
import com.example.util.CurrencyFormatUtil

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GameFormCollectorTrackingSection(
    formState: GameFormState
) {
    if (formState.isWishlist) return

    var expanded by remember(formState) {
        mutableStateOf(formState.hasCollectorTrackingFilled)
    }

    val summaryBadge = buildList {
        if (formState.playStatus != PlayStatus.NONE) add(formState.playStatus.label)
        if (formState.loanedTo.isNotBlank()) add("Prêté à ${formState.loanedTo.trim()}")
        if (formState.saleStatus != SaleStatus.KEEP) add(formState.saleStatus.label)
    }.joinToString(" • ")

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("section_collector_tracking")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 14.dp)
                    .testTag("toggle_collector_tracking"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.TrackChanges,
                        contentDescription = null,
                        tint = BrandPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Suivi, Prêt & Revente",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!expanded && summaryBadge.isNotBlank()) {
                            Text(
                                text = summaryBadge,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Replier" else "Déplier",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                ) {
                    // 1. Backlog / Progression
                    Text(
                        text = "Progression (Backlog)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PlayStatus.entries.forEach { statusOption ->
                            FilterChip(
                                selected = formState.playStatus == statusOption,
                                onClick = { formState.playStatus = statusOption },
                                label = { Text(statusOption.label, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrandPrimary.copy(alpha = 0.16f),
                                    selectedLabelColor = BrandPrimary
                                ),
                                modifier = Modifier.testTag("chip_play_status_${statusOption.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(14.dp))

                    // 2. Loan management
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = AmberGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Prêt en cours",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = formState.loanedTo,
                        onValueChange = { formState.loanedTo = it },
                        label = { Text("Prêté à (nom de la personne)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_loaned_to"),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = formState.loanedDate,
                            onValueChange = { formState.loanedDate = it },
                            label = { Text("Date du prêt (JJ/MM/AAAA)") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_loaned_date"),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )
                        OutlinedButton(
                            onClick = { formState.setLoanDateToday() },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("btn_loan_date_today")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Today,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Aujourd'hui", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    if (formState.loanedTo.isNotBlank() || formState.loanedDate.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { formState.markLoanReturned() },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_form_mark_returned")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldMint,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Marquer comme rendu",
                                fontWeight = FontWeight.SemiBold,
                                color = EmeraldMint
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(14.dp))

                    // 3. Duplicates & Resale
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Sell,
                            contentDescription = null,
                            tint = EmeraldMint,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Doublon / Revente",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SaleStatus.entries.forEach { saleOption ->
                            FilterChip(
                                selected = formState.saleStatus == saleOption,
                                onClick = { formState.saleStatus = saleOption },
                                label = { Text(saleOption.label, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = when (saleOption) {
                                        SaleStatus.KEEP -> BrandPrimary.copy(alpha = 0.16f)
                                        SaleStatus.FOR_SALE_OR_TRADE -> AmberGold.copy(alpha = 0.2f)
                                        SaleStatus.SOLD -> EmeraldMint.copy(alpha = 0.2f)
                                    },
                                    selectedLabelColor = when (saleOption) {
                                        SaleStatus.KEEP -> BrandPrimary
                                        SaleStatus.FOR_SALE_OR_TRADE -> AmberGold
                                        SaleStatus.SOLD -> EmeraldMint
                                    }
                                ),
                                modifier = Modifier.testTag("chip_sale_status_${saleOption.name.lowercase()}")
                            )
                        }
                    }

                    AnimatedVisibility(visible = formState.saleStatus == SaleStatus.SOLD) {
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                            OutlinedTextField(
                                value = formState.soldPriceText,
                                onValueChange = { formState.soldPriceText = it },
                                label = { Text("Prix de vente réel (€)") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_sold_price"),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = formState.soldDate,
                                    onValueChange = { formState.soldDate = it },
                                    label = { Text("Date de vente (JJ/MM/AAAA)") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("input_sold_date"),
                                    shape = RoundedCornerShape(12.dp),
                                    singleLine = true
                                )
                                OutlinedButton(
                                    onClick = { formState.setSoldDateToday() },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("btn_sold_date_today")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Today,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Aujourd'hui", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }

                            val parsedSold = formState.soldPriceText.trim().replace(',', '.').replace(" ", "").toDoubleOrNull()
                            val parsedPurchase = formState.purchasePriceText.trim().replace(',', '.').replace(" ", "").toDoubleOrNull() ?: 0.0
                            if (parsedSold != null && parsedSold >= 0.0) {
                                val diff = parsedSold - parsedPurchase
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (diff >= 0.0) EmeraldMint.copy(alpha = 0.12f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Plus-value réalisée sur cet exemplaire : ${CurrencyFormatUtil.formatSignedEuro(diff)}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (diff >= 0.0) EmeraldMint else MaterialTheme.colorScheme.error,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
