package com.example.ui.components.importing

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GameItem
import com.example.ui.components.ImportDestinationMode
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.EmeraldMint
import com.example.util.CsvParseResult
import java.util.Locale

@Composable
internal fun ImportPreviewStep(
    result: CsvParseResult,
    existingKeys: Set<String>,
    finalGamesToImport: List<GameItem>,
    duplicateCount: Int,
    destinationMode: ImportDestinationMode,
    onDestinationModeChanged: (ImportDestinationMode) -> Unit,
    skipExistingDuplicates: Boolean,
    onSkipExistingDuplicatesChanged: (Boolean) -> Unit,
    selectionMap: MutableMap<Int, Boolean>,
    isImporting: Boolean,
    onChangeFile: () -> Unit,
    onConfirmImport: () -> Unit
) {
    // Summary banner
    Card(
        colors = CardDefaults.cardColors(
            containerColor = EmeraldMint.copy(alpha = 0.08f)
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        tint = EmeraldMint,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = result.fileName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val formatLabel = when {
                    result.fileName.endsWith(".ods", true) || result.fileName.endsWith(".odt", true) -> "OpenDocument"
                    result.fileName.endsWith(".xls", true) || result.fileName.endsWith(".xlsx", true) -> "Excel"
                    result.fileName.endsWith(".vcs", true) || result.fileName.endsWith(".ics", true) -> "vCalendar / VCS"
                    result.fileName.contains("google_sheet", true) -> "Google Sheets"
                    else -> "Séparateur: '${result.detectedDelimiter}'"
                }
                Text(
                    text = formatLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${result.games.size} jeux détectés",
                    fontWeight = FontWeight.Bold,
                    color = EmeraldMint,
                    fontSize = 14.sp
                )
                Text(
                    text = "Prêts à importer : ${finalGamesToImport.size}",
                    fontWeight = FontWeight.Bold,
                    color = BrandPrimary,
                    fontSize = 14.sp
                )
            }

            val totalEstimatedBatch = remember(finalGamesToImport) {
                finalGamesToImport.sumOf { it.estimatedValue }
            }
            if (totalEstimatedBatch > 0.0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = String.format(Locale.FRANCE, "Valeur estimée du lot : %.2f €", totalEstimatedBatch),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = EmeraldMint
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // Destination options
    Text(
        text = "Destination dans GameDex",
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp
    )
    Spacer(modifier = Modifier.height(6.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ImportDestinationMode.entries.forEach { mode ->
            val isSelected = destinationMode == mode
            FilterChip(
                selected = isSelected,
                onClick = { onDestinationModeChanged(mode) },
                label = { Text(mode.label, fontSize = 12.sp) },
                leadingIcon = if (isSelected) {
                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                } else null,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = BrandPrimary,
                    selectedLabelColor = Color.White
                ),
                modifier = Modifier.testTag("import_mode_${mode.name.lowercase()}")
            )
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    // Duplicate management
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Ignorer les doublons déjà présents",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (duplicateCount > 0) {
                Text(
                    text = "$duplicateCount jeu(x) déjà dans votre collection",
                    fontSize = 11.sp,
                    color = AmberGold
                )
            }
        }
        Switch(
            checked = skipExistingDuplicates,
            onCheckedChange = onSkipExistingDuplicatesChanged,
            modifier = Modifier.testTag("import_skip_duplicates_switch")
        )
    }

    Spacer(modifier = Modifier.height(12.dp))

    val duplicateFlags = remember(result, existingKeys) {
        result.games.map { game ->
            existingKeys.contains("${game.title.trim().lowercase()}_${game.platform.trim().lowercase()}")
        }
    }
    val allPreviewSelected by remember(result, selectionMap) {
        derivedStateOf {
            result.games.indices.all { selectionMap[it] ?: true }
        }
    }

    // Games Preview List
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "Aperçu des jeux (${finalGamesToImport.size})",
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
        )
        Text(
            text = if (allPreviewSelected) "Tout désélectionner" else "Tout sélectionner",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = BrandPrimary,
            modifier = Modifier
                .clickable {
                    val nextSelected = !allPreviewSelected
                    result.games.indices.forEach { selectionMap[it] = nextSelected }
                }
                .padding(4.dp)
        )
    }

    Spacer(modifier = Modifier.height(6.dp))

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 240.dp)
    ) {
        items(
            count = result.games.size,
            key = { index -> "${index}_${result.games[index].title}_${result.games[index].platform}" }
        ) { index ->
            ImportPreviewGameRow(
                game = result.games[index],
                isSelected = selectionMap[index] ?: true,
                isDuplicate = duplicateFlags[index],
                skipExistingDuplicates = skipExistingDuplicates,
                onCheckedChange = { selectionMap[index] = it }
            )
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    // Actions: Import vs Change File
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedButton(
            onClick = onChangeFile,
            enabled = !isImporting,
            modifier = Modifier
                .weight(1f)
                .testTag("import_change_file_button")
        ) {
            Text("Changer")
        }

        Button(
            onClick = onConfirmImport,
            enabled = !isImporting && finalGamesToImport.isNotEmpty(),
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldMint),
            modifier = Modifier
                .weight(2f)
                .testTag("import_confirm_button")
        ) {
            if (isImporting) {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Importation...")
            } else {
                Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Importer (${finalGamesToImport.size})")
            }
        }
    }

    Spacer(modifier = Modifier.height(20.dp))
}
