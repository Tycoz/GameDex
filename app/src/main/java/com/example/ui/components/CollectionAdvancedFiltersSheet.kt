package com.example.ui.components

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Euro
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PlayStatus
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.FairCondition
import com.example.util.QualityAuditCounts
import com.example.util.QualityAuditFilter
import com.example.util.SpecialStatusFilter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CollectionAdvancedFiltersSheet(
    selectedPlayStatus: PlayStatus?,
    selectedSpecialFilter: SpecialStatusFilter,
    loanedCount: Int,
    forSaleCount: Int,
    soldCount: Int,
    onSelectPlayStatus: (PlayStatus?) -> Unit,
    onSelectSpecialFilter: (SpecialStatusFilter) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    selectedQualityAuditFilter: QualityAuditFilter? = null,
    qualityAuditCounts: QualityAuditCounts = QualityAuditCounts(),
    onSelectQualityAuditFilter: (QualityAuditFilter?) -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("collection_advanced_filters_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = BrandPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Filtres avancés",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("btn_close_advanced_filters")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Fermer"
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Section 1: Specific collector status
            Text(
                text = "Statut spécifique",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Par défaut, les jeux marqués « Vendu » sont masqués de la collection active.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SpecialStatusFilter.entries.forEach { filter ->
                    val label = when (filter) {
                        SpecialStatusFilter.ACTIVE -> filter.label
                        SpecialStatusFilter.LOANED -> if (loanedCount > 0) "${filter.label} ($loanedCount)" else filter.label
                        SpecialStatusFilter.FOR_SALE_OR_TRADE -> if (forSaleCount > 0) "${filter.label} ($forSaleCount)" else filter.label
                        SpecialStatusFilter.SOLD -> if (soldCount > 0) "${filter.label} ($soldCount)" else filter.label
                    }
                    val accent = when (filter) {
                        SpecialStatusFilter.ACTIVE -> BrandPrimary
                        SpecialStatusFilter.LOANED -> AmberGold
                        SpecialStatusFilter.FOR_SALE_OR_TRADE -> AmberGold
                        SpecialStatusFilter.SOLD -> EmeraldMint
                    }
                    FilterChip(
                        selected = selectedSpecialFilter == filter,
                        onClick = { onSelectSpecialFilter(filter) },
                        leadingIcon = {
                            val icon = when (filter) {
                                SpecialStatusFilter.ACTIVE -> Icons.Default.SportsEsports
                                SpecialStatusFilter.LOANED -> Icons.Default.Person
                                SpecialStatusFilter.FOR_SALE_OR_TRADE -> Icons.Default.Sell
                                SpecialStatusFilter.SOLD -> Icons.Default.Sell
                            }
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.18f),
                            selectedLabelColor = accent,
                            selectedLeadingIconColor = accent
                        ),
                        modifier = Modifier.testTag("filter_special_${filter.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(16.dp))

            // Section 2: Backlog / PlayStatus
            Text(
                text = "Progression (Backlog)",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedPlayStatus == null,
                    onClick = { onSelectPlayStatus(null) },
                    label = { Text("Tous", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BrandPrimary.copy(alpha = 0.16f),
                        selectedLabelColor = BrandPrimary
                    ),
                    modifier = Modifier.testTag("filter_play_status_all")
                )

                PlayStatus.filterOptions().forEach { statusOption ->
                    val statusColor = getPlayStatusColor(statusOption)
                    FilterChip(
                        selected = selectedPlayStatus == statusOption,
                        onClick = { onSelectPlayStatus(statusOption) },
                        label = { Text(statusOption.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = statusColor.copy(alpha = 0.16f),
                            selectedLabelColor = statusColor
                        ),
                        modifier = Modifier.testTag("filter_play_status_${statusOption.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(16.dp))

            // Section 3: Quality Audit (Incomplete records)
            Text(
                text = "Audit qualité (Fiches incomplètes)",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Identifiez en un clic les jeux possédés auxquels il manque une information clé.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QualityAuditFilter.entries.forEach { auditFilter ->
                    val count = qualityAuditCounts.countFor(auditFilter)
                    val isSelected = selectedQualityAuditFilter == auditFilter
                    val icon = when (auditFilter) {
                        QualityAuditFilter.MISSING_COVER -> Icons.Default.BrokenImage
                        QualityAuditFilter.MISSING_BARCODE -> Icons.Default.QrCodeScanner
                        QualityAuditFilter.MISSING_PURCHASE_PRICE -> Icons.Default.Euro
                        QualityAuditFilter.MISSING_ESTIMATED_VALUE -> Icons.Default.TrendingUp
                    }
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            onSelectQualityAuditFilter(if (isSelected) null else auditFilter)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "${auditFilter.label} ($count)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FairCondition.copy(alpha = 0.18f),
                            selectedLabelColor = FairCondition,
                            selectedLeadingIconColor = FairCondition
                        ),
                        modifier = Modifier.testTag("filter_quality_${auditFilter.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onReset()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("btn_reset_advanced_filters")
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Réinitialiser", fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("btn_apply_advanced_filters")
                ) {
                    Text("Appliquer", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
