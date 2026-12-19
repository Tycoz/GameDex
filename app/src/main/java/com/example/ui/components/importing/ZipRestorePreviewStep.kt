package com.example.ui.components.importing

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DevicesOther
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.HardwareTeal
import com.example.util.ZipBackupInspection
import com.example.util.ZipRestoreDuplicateMode
import com.example.util.ZipRestoreSummary

@Composable
internal fun ZipRestorePreviewStep(
    inspection: ZipBackupInspection,
    duplicateMode: ZipRestoreDuplicateMode,
    onDuplicateModeChanged: (ZipRestoreDuplicateMode) -> Unit,
    isRestoring: Boolean,
    progressCurrent: Int,
    progressTotal: Int,
    progressStatusText: String,
    errorMessage: String?,
    restoreSummary: ZipRestoreSummary?,
    onChangeFile: () -> Unit,
    onConfirmRestore: () -> Unit,
    onCloseAfterSuccess: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .testTag("zip_restore_preview_step")
    ) {
        // Archive filename header card
        Surface(
            color = EmeraldMint.copy(alpha = 0.1f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(EmeraldMint.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderZip,
                        contentDescription = null,
                        tint = EmeraldMint,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sauvegarde complète détectée",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = inspection.fileName,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Detected content metrics
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ZipMetricTile(
                icon = Icons.Default.SportsEsports,
                tint = BrandPrimary,
                value = inspection.games.size.toString(),
                label = "Jeux détectés",
                modifier = Modifier.weight(1f)
            )
            ZipMetricTile(
                icon = Icons.Default.Image,
                tint = EmeraldMint,
                value = inspection.availableCoverEntries.size.toString(),
                label = "Jaquettes",
                modifier = Modifier.weight(1f)
            )
            if (inspection.hardwareItems.isNotEmpty()) {
                ZipMetricTile(
                    icon = Icons.Default.DevicesOther,
                    tint = HardwareTeal,
                    value = inspection.hardwareItems.size.toString(),
                    label = "Matériel",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (inspection.matchedExistingCount > 0) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                color = AmberGold.copy(alpha = 0.12f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = AmberGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    val repairText = if (inspection.missingCoverMatchesCount > 0) {
                        " (${inspection.missingCoverMatchesCount} jaquette${if (inspection.missingCoverMatchesCount > 1) "s" else ""} manquante${if (inspection.missingCoverMatchesCount > 1) "s" else ""} ou brisée${if (inspection.missingCoverMatchesCount > 1) "s" else ""} réparable${if (inspection.missingCoverMatchesCount > 1) "s" else ""})"
                    } else {
                        ""
                    }
                    Text(
                        text = "${inspection.matchedExistingCount} jeu${if (inspection.matchedExistingCount > 1) "x" else ""} déjà présent${if (inspection.matchedExistingCount > 1) "s" else ""} dans votre collection$repairText.",
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Duplicate mode selector
        Text(
            text = "Stratégie de restauration",
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))

        ZipRestoreDuplicateMode.entries.forEach { mode ->
            val selected = duplicateMode == mode
            val borderColor = if (selected) EmeraldMint else MaterialTheme.colorScheme.outlineVariant
            val bgColor = if (selected) EmeraldMint.copy(alpha = 0.08f) else Color.Transparent

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgColor)
                    .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                    .clickable(enabled = !isRestoring && restoreSummary == null) {
                        onDuplicateModeChanged(mode)
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("zip_restore_mode_${mode.name.lowercase()}")
            ) {
                RadioButton(
                    selected = selected,
                    onClick = { if (!isRestoring && restoreSummary == null) onDuplicateModeChanged(mode) },
                    enabled = !isRestoring && restoreSummary == null,
                    colors = RadioButtonDefaults.colors(selectedColor = EmeraldMint)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mode.label,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = mode.subtitle,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Progress indicator while extracting covers & syncing Firestore
        AnimatedVisibility(visible = isRestoring) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .testTag("zip_restore_progress_container")
            ) {
                if (progressTotal > 0) {
                    val fraction = (progressCurrent.toFloat() / progressTotal.toFloat()).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { fraction },
                        color = EmeraldMint,
                        trackColor = EmeraldMint.copy(alpha = 0.18f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                } else {
                    LinearProgressIndicator(
                        color = EmeraldMint,
                        trackColor = EmeraldMint.copy(alpha = 0.18f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = progressStatusText.ifBlank { "Restauration en cours..." },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = EmeraldMint
                )
            }
        }

        // Error banner
        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = errorMessage,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        // Final summary banner after successful restore
        restoreSummary?.let { summary ->
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = EmeraldMint.copy(alpha = 0.14f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("zip_restore_summary_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldMint,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Restauration terminée !",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val detail = buildString {
                            append("${summary.importedGames} jeu${if (summary.importedGames > 1) "x" else ""} ajouté${if (summary.importedGames > 1) "s" else ""}")
                            append(" · ${summary.restoredCovers} jaquette${if (summary.restoredCovers > 1) "s" else ""} restaurée${if (summary.restoredCovers > 1) "s" else ""}")
                            if (summary.updatedExistingGames > 0) {
                                append(" · ${summary.updatedExistingGames} fiche${if (summary.updatedExistingGames > 1) "s" else ""} réparée${if (summary.updatedExistingGames > 1) "s" else ""}")
                            }
                            if (summary.importedHardware > 0) {
                                append(" · ${summary.importedHardware} matériel${if (summary.importedHardware > 1) "s" else ""} ajouté${if (summary.importedHardware > 1) "s" else ""}")
                            }
                        }
                        Text(
                            text = detail,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Action buttons
        if (restoreSummary != null) {
            Button(
                onClick = onCloseAfterSuccess,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldMint, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("zip_restore_done_button")
            ) {
                Text("Terminer", fontWeight = FontWeight.Bold)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onChangeFile,
                    enabled = !isRestoring,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("zip_restore_change_file_button")
                ) {
                    Text("Autre fichier", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = onConfirmRestore,
                    enabled = !isRestoring,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldMint,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1.3f)
                        .heightIn(min = 48.dp)
                        .testTag("zip_restore_confirm_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Restore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isRestoring) "Restauration..." else "Restaurer",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun ZipMetricTile(
    icon: ImageVector,
    tint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 17.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
