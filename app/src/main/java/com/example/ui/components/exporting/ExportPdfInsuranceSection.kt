package com.example.ui.components.exporting

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GameItem
import com.example.data.model.HardwareItem
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.HardwareTeal
import com.example.util.CurrencyFormatUtil
import com.example.util.PdfInsuranceExportUtil
import kotlinx.coroutines.launch

/**
 * Modular PDF Insurance Dossier section inside [com.example.ui.components.ExportCollectionSheet].
 */
@Composable
internal fun ExportPdfInsuranceSection(
    allGames: List<GameItem>,
    allHardware: List<HardwareItem>,
    selectedPlatform: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var includeHardwareInPdf by remember(allHardware.isNotEmpty()) { mutableStateOf(allHardware.isNotEmpty()) }
    var isGeneratingPdf by remember { mutableStateOf(false) }
    var pdfFeedbackMessage by remember { mutableStateOf<String?>(null) }
    var pdfFeedbackIsError by remember { mutableStateOf(false) }

    val pdfDossierSummary by remember(allGames, allHardware, selectedPlatform, includeHardwareInPdf) {
        derivedStateOf {
            PdfInsuranceExportUtil.prepareInsuranceDossier(
                allGames = allGames,
                selectedPlatform = selectedPlatform,
                hardwareItems = allHardware,
                includeHardware = includeHardwareInPdf
            )
        }
    }

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        if (uri != null) {
            val gamesSnapshot = allGames
            val hardwareSnapshot = allHardware
            val platformSnapshot = selectedPlatform
            val includeHwSnapshot = includeHardwareInPdf
            coroutineScope.launch {
                isGeneratingPdf = true
                pdfFeedbackMessage = null
                pdfFeedbackIsError = false
                try {
                    val success = PdfInsuranceExportUtil.writePdfToUri(
                        context = context,
                        uri = uri,
                        allGames = gamesSnapshot,
                        selectedPlatform = platformSnapshot,
                        hardwareItems = hardwareSnapshot,
                        includeHardware = includeHwSnapshot
                    )
                    if (success) {
                        pdfFeedbackMessage = "Dossier d'assurance PDF enregistré avec succès."
                        pdfFeedbackIsError = false
                        Toast.makeText(
                            context,
                            "Dossier d'assurance PDF enregistré avec succès !",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        pdfFeedbackMessage = "Impossible d'enregistrer le dossier PDF."
                        pdfFeedbackIsError = true
                        Toast.makeText(
                            context,
                            "Erreur lors de la génération du dossier PDF.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } finally {
                    isGeneratingPdf = false
                }
            }
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("export_pdf_insurance_section")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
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
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Dossier d'assurance (PDF)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Inventaire A4 multi-pages avec jaquettes et valorisation",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Collection possédée • ${pdfDossierSummary.scopeLabel}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val hwCount = pdfDossierSummary.hardwareItems.size
                        val summaryText = if (hwCount > 0) {
                            "${pdfDossierSummary.totalGames} jeu${if (pdfDossierSummary.totalGames > 1) "x" else ""} + $hwCount matériel${if (hwCount > 1) "s" else ""}"
                        } else {
                            "${pdfDossierSummary.totalGames} jeu${if (pdfDossierSummary.totalGames > 1) "x" else ""} inclus"
                        }
                        Text(
                            text = summaryText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = CurrencyFormatUtil.formatEuro(pdfDossierSummary.globalEstimatedValue),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = EmeraldMint
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { includeHardwareInPdf = !includeHardwareInPdf }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = includeHardwareInPdf,
                    onCheckedChange = { includeHardwareInPdf = it },
                    colors = CheckboxDefaults.colors(checkedColor = HardwareTeal)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Inclure l'inventaire matériel (Consoles & Accessoires)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${allHardware.size} élément${if (allHardware.size > 1) "s" else ""} enregistré${if (allHardware.size > 1) "s" else ""} (n° de série, boîte, cote)",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isGeneratingPdf) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_pdf_loading_indicator")
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = BrandPrimary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Génération du dossier d'assurance PDF en cours...",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = BrandPrimary
                    )
                }
            }

            pdfFeedbackMessage?.let { feedback ->
                Spacer(modifier = Modifier.height(10.dp))
                val feedbackColor = if (pdfFeedbackIsError) {
                    MaterialTheme.colorScheme.error
                } else {
                    EmeraldMint
                }
                Text(
                    text = feedback,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = feedbackColor,
                    modifier = Modifier.testTag("export_pdf_feedback_text")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            val hasPdfContent = pdfDossierSummary.games.isNotEmpty() || pdfDossierSummary.hardwareItems.isNotEmpty()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (!hasPdfContent) {
                            pdfFeedbackMessage = "Aucun jeu ni matériel à inclure dans le dossier PDF."
                            pdfFeedbackIsError = true
                            Toast.makeText(context, "Aucun élément à exporter en PDF.", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        createPdfLauncher.launch(PdfInsuranceExportUtil.generateDefaultFileName())
                    },
                    enabled = !isGeneratingPdf,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandPrimary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("export_pdf_save_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Enregistrer en PDF",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (!hasPdfContent) {
                            pdfFeedbackMessage = "Aucun jeu ni matériel à inclure dans le dossier PDF."
                            pdfFeedbackIsError = true
                            Toast.makeText(context, "Aucun élément à exporter en PDF.", Toast.LENGTH_SHORT).show()
                            return@OutlinedButton
                        }
                        val gamesSnapshot = allGames
                        val hardwareSnapshot = allHardware
                        val platformSnapshot = selectedPlatform
                        val includeHwSnapshot = includeHardwareInPdf
                        coroutineScope.launch {
                            isGeneratingPdf = true
                            pdfFeedbackMessage = null
                            pdfFeedbackIsError = false
                            try {
                                val fileUri = PdfInsuranceExportUtil.createCachePdfFile(
                                    context = context,
                                    allGames = gamesSnapshot,
                                    selectedPlatform = platformSnapshot,
                                    hardwareItems = hardwareSnapshot,
                                    includeHardware = includeHwSnapshot
                                )
                                if (fileUri != null) {
                                    val shared = PdfInsuranceExportUtil.sharePdfFile(context, fileUri)
                                    if (shared) {
                                        pdfFeedbackMessage = "Dossier PDF prêt au partage."
                                        pdfFeedbackIsError = false
                                    } else {
                                        pdfFeedbackMessage = "Impossible d'ouvrir le menu de partage."
                                        pdfFeedbackIsError = true
                                    }
                                } else {
                                    pdfFeedbackMessage = "Erreur lors de la préparation du fichier PDF."
                                    pdfFeedbackIsError = true
                                    Toast.makeText(context, "Erreur de génération du PDF.", Toast.LENGTH_SHORT).show()
                                }
                            } finally {
                                isGeneratingPdf = false
                            }
                        }
                    },
                    enabled = !isGeneratingPdf,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("export_pdf_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Partager le PDF",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
