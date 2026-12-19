package com.example.ui.components.exporting

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GameItem
import com.example.data.model.HardwareItem
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.EmeraldMint
import com.example.util.ZipBackupExportUtil
import com.example.util.ZipExportSummary
import kotlinx.coroutines.launch

/**
 * Dedicated Material 3 section inside [com.example.ui.components.ExportCollectionSheet] for creating
 * and sharing a complete self-contained ZIP backup (`collection.csv` + `covers/`, and optional `hardware.csv` + `hardware/`).
 */
@Composable
internal fun ZipBackupExportSection(
    filteredGames: List<GameItem>,
    filteredHardware: List<HardwareItem>,
    delimiter: Char,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var includeRemoteCovers by remember { mutableStateOf(true) }
    var isExportingZip by remember { mutableStateOf(false) }
    var progressCurrent by remember { mutableIntStateOf(0) }
    var progressTotal by remember { mutableIntStateOf(0) }
    var progressLabel by remember { mutableStateOf("") }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var feedbackIsError by remember { mutableStateOf(false) }

    val hasExportableData = filteredGames.isNotEmpty() || filteredHardware.isNotEmpty()

    val createZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? ->
        if (uri != null) {
            val gamesSnapshot = filteredGames
            val hardwareSnapshot = filteredHardware
            val delimiterSnapshot = delimiter
            val includeRemoteSnapshot = includeRemoteCovers
            coroutineScope.launch {
                isExportingZip = true
                progressCurrent = 0
                progressTotal = (gamesSnapshot.size + hardwareSnapshot.size).coerceAtLeast(1)
                progressLabel = "Préparation de l'archive..."
                feedbackMessage = null
                feedbackIsError = false
                try {
                    val summary = ZipBackupExportUtil.exportBackupToUri(
                        context = context,
                        uri = uri,
                        games = gamesSnapshot,
                        delimiter = delimiterSnapshot,
                        includeRemoteCovers = includeRemoteSnapshot,
                        hardwareItems = hardwareSnapshot,
                        onProgress = { current, total, label ->
                            progressCurrent = current
                            progressTotal = total.coerceAtLeast(1)
                            progressLabel = label
                        }
                    )
                    if (summary != null) {
                        val msg = formatZipExportSummary(summary, isShared = false)
                        feedbackMessage = msg
                        feedbackIsError = false
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    } else {
                        feedbackMessage = "Erreur lors de la création de la sauvegarde ZIP."
                        feedbackIsError = true
                        Toast.makeText(
                            context,
                            "Impossible d'enregistrer l'archive ZIP.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } finally {
                    isExportingZip = false
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Sauvegarde complète (ZIP + Jaquettes)",
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedCard(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.outlinedCardColors(
                containerColor = EmeraldMint.copy(alpha = 0.06f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("export_zip_backup_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(EmeraldMint.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FolderZip,
                            contentDescription = null,
                            tint = EmeraldMint,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Archive autonome CSV + Jaquettes",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val countSummary = buildString {
                            append("${filteredGames.size} jeu${if (filteredGames.size > 1) "x" else ""}")
                            if (filteredHardware.isNotEmpty()) {
                                append(" · ${filteredHardware.size} matériel${if (filteredHardware.size > 1) "s" else ""}")
                            }
                            append(" · séparateur '${if (delimiter == ';') ";" else ","}'")
                        }
                        Text(
                            text = countSummary,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Regroupe collection.csv et toutes vos jaquettes dans covers/ (ainsi que votre matériel si présent), directement lisible sur ordinateur et réimportable sur un nouveau téléphone.",
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = !isExportingZip) {
                            includeRemoteCovers = !includeRemoteCovers
                        }
                        .padding(vertical = 4.dp)
                        .testTag("export_zip_include_remote_toggle")
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Inclure les jaquettes distantes (réseau requis)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Télécharge les jaquettes web non encore en cache pour une archive 100 % hors ligne.",
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = includeRemoteCovers,
                        onCheckedChange = { if (!isExportingZip) includeRemoteCovers = it },
                        enabled = !isExportingZip,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = EmeraldMint
                        )
                    )
                }

                AnimatedVisibility(visible = isExportingZip) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                            .testTag("export_zip_progress_container")
                    ) {
                        val fraction = if (progressTotal > 0) {
                            (progressCurrent.toFloat() / progressTotal.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        LinearProgressIndicator(
                            progress = { fraction },
                            color = EmeraldMint,
                            trackColor = EmeraldMint.copy(alpha = 0.18f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Export : $progressCurrent / $progressTotal jaquettes...",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldMint
                        )
                        if (progressLabel.isNotBlank()) {
                            Text(
                                text = progressLabel,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                feedbackMessage?.let { msg ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = msg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (feedbackIsError) MaterialTheme.colorScheme.error else EmeraldMint,
                        modifier = Modifier.testTag("export_zip_feedback_text")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (!hasExportableData) {
                                feedbackMessage = "Aucun jeu ni matériel à inclure dans la sauvegarde ZIP."
                                feedbackIsError = true
                                Toast.makeText(context, "Aucun élément à sauvegarder.", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            createZipLauncher.launch(ZipBackupExportUtil.generateDefaultFileName())
                        },
                        enabled = !isExportingZip,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldMint,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("export_zip_save_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Enregistrer en ZIP",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (!hasExportableData) {
                                feedbackMessage = "Aucun jeu ni matériel à inclure dans la sauvegarde ZIP."
                                feedbackIsError = true
                                Toast.makeText(context, "Aucun élément à sauvegarder.", Toast.LENGTH_SHORT).show()
                                return@OutlinedButton
                            }
                            val gamesSnapshot = filteredGames
                            val hardwareSnapshot = filteredHardware
                            val delimiterSnapshot = delimiter
                            val includeRemoteSnapshot = includeRemoteCovers
                            coroutineScope.launch {
                                isExportingZip = true
                                progressCurrent = 0
                                progressTotal = (gamesSnapshot.size + hardwareSnapshot.size).coerceAtLeast(1)
                                progressLabel = "Création de l'archive ZIP..."
                                feedbackMessage = null
                                feedbackIsError = false
                                try {
                                    val result = ZipBackupExportUtil.createCacheZipFile(
                                        context = context,
                                        games = gamesSnapshot,
                                        delimiter = delimiterSnapshot,
                                        includeRemoteCovers = includeRemoteSnapshot,
                                        hardwareItems = hardwareSnapshot,
                                        onProgress = { current, total, label ->
                                            progressCurrent = current
                                            progressTotal = total.coerceAtLeast(1)
                                            progressLabel = label
                                        }
                                    )
                                    if (result != null) {
                                        val (fileUri, summary) = result
                                        val shared = ZipBackupExportUtil.shareZipFile(context, fileUri)
                                        if (shared) {
                                            feedbackMessage = formatZipExportSummary(summary, isShared = true)
                                            feedbackIsError = false
                                        } else {
                                            feedbackMessage = "Impossible d'ouvrir le menu de partage Android."
                                            feedbackIsError = true
                                        }
                                    } else {
                                        feedbackMessage = "Erreur lors de la préparation de l'archive ZIP."
                                        feedbackIsError = true
                                        Toast.makeText(
                                            context,
                                            "Erreur de génération du ZIP.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                } finally {
                                    isExportingZip = false
                                }
                            }
                        },
                        enabled = !isExportingZip,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("export_zip_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            tint = BrandPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Partager le ZIP",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

private fun formatZipExportSummary(summary: ZipExportSummary, isShared: Boolean): String {
    val prefix = if (isShared) "Archive prête au partage" else "Sauvegarde ZIP enregistrée"
    return buildString {
        append("$prefix : ${summary.exportedGames} jeu${if (summary.exportedGames > 1) "x" else ""}")
        append(", ${summary.exportedCovers} jaquette${if (summary.exportedCovers > 1) "s" else ""} incluse${if (summary.exportedCovers > 1) "s" else ""}")
        if (summary.skippedCovers > 0) {
            append(" (${summary.skippedCovers} ignorée${if (summary.skippedCovers > 1) "s" else ""})")
        }
        if (summary.exportedHardware > 0) {
            append(", ${summary.exportedHardware} matériel${if (summary.exportedHardware > 1) "s" else ""}")
        }
        append(".")
    }
}
