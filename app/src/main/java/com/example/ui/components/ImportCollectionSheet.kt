package com.example.ui.components

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GameItem
import com.example.data.model.HardwareItem
import com.example.ui.components.importing.ImportPreviewStep
import com.example.ui.components.importing.ImportSourceSelectionStep
import com.example.ui.components.importing.ZipRestorePreviewStep
import com.example.ui.theme.EmeraldMint
import com.example.util.CsvImportUtil
import com.example.util.CsvParseResult
import com.example.util.MultiFormatImportUtil
import com.example.util.PreparedZipRestore
import com.example.util.ZipBackupImportUtil
import com.example.util.ZipBackupInspection
import com.example.util.ZipRestoreDuplicateMode
import com.example.util.ZipRestoreSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ImportDestinationMode(val label: String) {
    ORIGINAL("Selon le CSV"),
    ALL_COLLECTION("Tous en Collection"),
    ALL_WISHLIST("Tous en Wishlist")
}

private val SUPPORTED_IMPORT_MIME_TYPES = arrayOf(
    "text/*",
    "text/comma-separated-values",
    "text/csv",
    "text/plain",
    "text/calendar",
    "text/x-vcalendar",
    "application/csv",
    "application/vnd.ms-excel",
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    "application/vnd.oasis.opendocument.spreadsheet",
    "application/vnd.oasis.opendocument.text",
    "*/*"
)

private val SUPPORTED_ZIP_MIME_TYPES = arrayOf(
    "application/zip",
    "application/x-zip-compressed",
    "application/octet-stream"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportCollectionSheet(
    existingGames: List<GameItem>,
    onImportConfirmed: (List<GameItem>, onResult: (Boolean) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    existingHardware: List<HardwareItem> = emptyList(),
    onZipRestoreConfirmed: ((
        PreparedZipRestore,
        onProgress: (Int, Int, String) -> Unit,
        onComplete: (Result<ZipRestoreSummary>) -> Unit
    ) -> Unit)? = null
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var parseResult by remember { mutableStateOf<CsvParseResult?>(null) }
    var isPastingText by remember { mutableStateOf(false) }
    var pastedCsvText by remember { mutableStateOf("") }
    var isGoogleSheetsActive by remember { mutableStateOf(false) }
    var googleSheetUrlInput by remember { mutableStateOf("") }
    var isLoadingGoogleSheet by remember { mutableStateOf(false) }
    var isImporting by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    var isLoadingFile by remember { mutableStateOf(false) }
    var isParsingPastedText by remember { mutableStateOf(false) }
    var destinationMode by remember { mutableStateOf(ImportDestinationMode.ORIGINAL) }
    var skipExistingDuplicates by remember { mutableStateOf(true) }

    // Complete ZIP Backup Restore state
    var selectedZipUri by remember { mutableStateOf<Uri?>(null) }
    var zipInspection by remember { mutableStateOf<ZipBackupInspection?>(null) }
    var isLoadingZip by remember { mutableStateOf(false) }
    var zipDuplicateMode by remember { mutableStateOf(ZipRestoreDuplicateMode.MERGE_MISSING_COVERS) }
    var isRestoringZip by remember { mutableStateOf(false) }
    var zipProgressCurrent by remember { mutableIntStateOf(0) }
    var zipProgressTotal by remember { mutableIntStateOf(0) }
    var zipProgressStatusText by remember { mutableStateOf("") }
    var zipRestoreError by remember { mutableStateOf<String?>(null) }
    var zipRestoreSummary by remember { mutableStateOf<ZipRestoreSummary?>(null) }

    // Map of game index -> Boolean (selected for import)
    val selectionMap = remember(parseResult) {
        mutableStateMapOf<Int, Boolean>().apply {
            parseResult?.games?.indices?.forEach { put(it, true) }
        }
    }

    var lastErrorMessage by remember { mutableStateOf<String?>(null) }

    // Android Storage Access Framework picker for complete .ZIP backup archives
    val zipPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            isLoadingZip = true
            lastErrorMessage = null
            zipRestoreError = null
            zipRestoreSummary = null
            coroutineScope.launch {
                try {
                    val inspection = ZipBackupImportUtil.inspectBackupUri(
                        context = context,
                        uri = uri,
                        existingGames = existingGames
                    )
                    if (inspection.isValid) {
                        selectedZipUri = uri
                        zipInspection = inspection
                        parseResult = null
                        lastErrorMessage = null
                    } else {
                        selectedZipUri = null
                        zipInspection = null
                        val err = inspection.errorMessage ?: "Archive ZIP invalide ou vide."
                        lastErrorMessage = err
                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                    }
                } finally {
                    isLoadingZip = false
                }
            }
        }
    }

    // Android Storage Access Framework picker for CSV / Excel / OpenDocument / Calendar files
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            isLoadingFile = true
            lastErrorMessage = null
            coroutineScope.launch {
                try {
                    val result = withContext(Dispatchers.IO) {
                        MultiFormatImportUtil.parseFromUri(context, uri)
                    }
                    parseResult = result
                    if (result.games.isEmpty()) {
                        val err = result.errorMessages.firstOrNull() ?: "Aucun jeu détecté dans le fichier."
                        lastErrorMessage = err
                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                    } else {
                        lastErrorMessage = null
                    }
                } finally {
                    isLoadingFile = false
                }
            }
        }
    }

    // Existing games normalized key set for duplicate detection
    val existingKeys = remember(existingGames) {
        existingGames.map { "${it.title.trim().lowercase()}_${it.platform.trim().lowercase()}" }.toSet()
    }

    val finalGamesToImport by remember(parseResult, destinationMode, skipExistingDuplicates, selectionMap) {
        derivedStateOf {
            val raw = parseResult?.games ?: return@derivedStateOf emptyList<GameItem>()
            raw.filterIndexed { index, game ->
                val isSelected = selectionMap[index] ?: true
                if (!isSelected) return@filterIndexed false
                if (skipExistingDuplicates) {
                    val key = "${game.title.trim().lowercase()}_${game.platform.trim().lowercase()}"
                    if (existingKeys.contains(key)) return@filterIndexed false
                }
                true
            }.map { game ->
                when (destinationMode) {
                    ImportDestinationMode.ORIGINAL -> game
                    ImportDestinationMode.ALL_COLLECTION -> game.copy(isWishlist = false)
                    ImportDestinationMode.ALL_WISHLIST -> game.copy(isWishlist = true)
                }
            }
        }
    }

    val duplicateCount by remember(parseResult, existingKeys) {
        derivedStateOf {
            parseResult?.games?.count { game ->
                val key = "${game.title.trim().lowercase()}_${game.platform.trim().lowercase()}"
                existingKeys.contains(key)
            } ?: 0
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier.testTag("import_collection_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(EmeraldMint.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FolderOpen,
                            contentDescription = null,
                            tint = EmeraldMint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Importer une collection",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "ZIP complet, Google Sheets, ODS/ODT, XLS/XLSX, VCS ou CSV",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("import_dialog_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Fermer",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val activeZipInspection = zipInspection
            val activeZipUri = selectedZipUri
            val activeResult = parseResult
            if (activeZipInspection != null && activeZipInspection.isValid && activeZipUri != null) {
                ZipRestorePreviewStep(
                    inspection = activeZipInspection,
                    duplicateMode = zipDuplicateMode,
                    onDuplicateModeChanged = { zipDuplicateMode = it },
                    isRestoring = isRestoringZip,
                    progressCurrent = zipProgressCurrent,
                    progressTotal = zipProgressTotal,
                    progressStatusText = zipProgressStatusText,
                    errorMessage = zipRestoreError,
                    restoreSummary = zipRestoreSummary,
                    onChangeFile = {
                        selectedZipUri = null
                        zipInspection = null
                        zipRestoreError = null
                        zipRestoreSummary = null
                    },
                    onConfirmRestore = {
                        if (isRestoringZip) return@ZipRestorePreviewStep
                        isRestoringZip = true
                        zipRestoreError = null
                        zipProgressCurrent = 0
                        zipProgressTotal = activeZipInspection.detectedCoverCount.coerceAtLeast(1)
                        zipProgressStatusText = "Extraction des jaquettes locales..."
                        coroutineScope.launch {
                            val preparedResult = ZipBackupImportUtil.prepareRestoreFromUri(
                                context = context,
                                uri = activeZipUri,
                                inspection = activeZipInspection,
                                existingGames = existingGames,
                                duplicateMode = zipDuplicateMode,
                                existingHardware = existingHardware,
                                onProgress = { current, total, label ->
                                    zipProgressCurrent = current
                                    zipProgressTotal = total
                                    zipProgressStatusText = "Extraction jaquettes : $current / $total ($label)"
                                }
                            )
                            preparedResult.onFailure { err ->
                                isRestoringZip = false
                                zipRestoreError = err.localizedMessage ?: "Échec de l'extraction de l'archive ZIP."
                            }.onSuccess { prepared ->
                                val hasWork = prepared.newGamesToCreate.isNotEmpty() ||
                                    prepared.existingGamesToUpdate.isNotEmpty() ||
                                    prepared.newHardwareToCreate.isNotEmpty()
                                if (!hasWork) {
                                    isRestoringZip = false
                                    zipRestoreSummary = ZipRestoreSummary(
                                        importedGames = 0,
                                        restoredCovers = 0,
                                        updatedExistingGames = 0,
                                        importedHardware = 0
                                    )
                                    Toast.makeText(
                                        context,
                                        "Votre collection est déjà à jour avec cette sauvegarde.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    return@onSuccess
                                }

                                val restoreHandler = onZipRestoreConfirmed
                                if (restoreHandler != null) {
                                    zipProgressStatusText = "Enregistrement dans votre collection..."
                                    restoreHandler(
                                        prepared,
                                        { current, total, label ->
                                            zipProgressCurrent = current
                                            zipProgressTotal = total
                                            zipProgressStatusText = label
                                        },
                                        { result ->
                                            isRestoringZip = false
                                            result.onSuccess { summary ->
                                                zipRestoreSummary = summary
                                            }.onFailure { err ->
                                                zipRestoreError = err.localizedMessage
                                                    ?: "Erreur lors de l'enregistrement des données."
                                            }
                                        }
                                    )
                                } else {
                                    // Fallback when only basic onImportConfirmed is wired
                                    onImportConfirmed(prepared.newGamesToCreate) { ok ->
                                        isRestoringZip = false
                                        if (ok) {
                                            zipRestoreSummary = ZipRestoreSummary(
                                                importedGames = prepared.newGamesToCreate.size,
                                                restoredCovers = prepared.restoredCoversCount,
                                                updatedExistingGames = 0
                                            )
                                        } else {
                                            zipRestoreError = "La restauration a échoué."
                                        }
                                    }
                                }
                            }
                        }
                    },
                    onCloseAfterSuccess = onDismiss
                )
            } else if (activeResult == null || activeResult.games.isEmpty()) {
                ImportSourceSelectionStep(
                    lastErrorMessage = lastErrorMessage,
                    isLoadingFile = isLoadingFile,
                    isLoadingZip = isLoadingZip,
                    onPickZipBackup = { zipPickerLauncher.launch(SUPPORTED_ZIP_MIME_TYPES) },
                    isGoogleSheetsActive = isGoogleSheetsActive,
                    onToggleGoogleSheets = { isGoogleSheetsActive = !isGoogleSheetsActive },
                    googleSheetUrlInput = googleSheetUrlInput,
                    onGoogleSheetUrlChanged = { googleSheetUrlInput = it },
                    isLoadingGoogleSheet = isLoadingGoogleSheet,
                    onPickFile = { filePickerLauncher.launch(SUPPORTED_IMPORT_MIME_TYPES) },
                    onLoadGoogleSheet = {
                        if (googleSheetUrlInput.isBlank()) {
                            Toast.makeText(context, "Veuillez coller un lien Google Sheets.", Toast.LENGTH_SHORT).show()
                        } else {
                            isLoadingGoogleSheet = true
                            lastErrorMessage = null
                            coroutineScope.launch {
                                try {
                                    val result = MultiFormatImportUtil.fetchAndParseGoogleSheet(googleSheetUrlInput)
                                    result.onSuccess { res ->
                                        if (res.games.isEmpty()) {
                                            lastErrorMessage = res.errorMessages.firstOrNull() ?: "Aucun jeu détecté dans la feuille."
                                        } else {
                                            parseResult = res
                                            lastErrorMessage = null
                                        }
                                    }.onFailure { err ->
                                        lastErrorMessage = err.localizedMessage ?: "Erreur d'importation Google Sheets"
                                        Toast.makeText(context, lastErrorMessage, Toast.LENGTH_LONG).show()
                                    }
                                } finally {
                                    isLoadingGoogleSheet = false
                                }
                            }
                        }
                    },
                    isPastingText = isPastingText,
                    onTogglePastingText = { isPastingText = !isPastingText },
                    pastedCsvText = pastedCsvText,
                    onPastedCsvTextChanged = { pastedCsvText = it },
                    isParsingPastedText = isParsingPastedText,
                    onParsePastedCsv = {
                        if (pastedCsvText.isNotBlank() && !isParsingPastedText) {
                            isParsingPastedText = true
                            val textToParse = pastedCsvText
                            coroutineScope.launch {
                                try {
                                    val result = withContext(Dispatchers.IO) {
                                        CsvImportUtil.parseCsvString(textToParse)
                                    }
                                    parseResult = result
                                    if (result.games.isEmpty()) {
                                        val err = result.errorMessages.firstOrNull() ?: "Aucun jeu détecté."
                                        lastErrorMessage = err
                                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                    } else {
                                        lastErrorMessage = null
                                    }
                                } finally {
                                    isParsingPastedText = false
                                }
                            }
                        }
                    }
                )
            } else {
                ImportPreviewStep(
                    result = activeResult,
                    existingKeys = existingKeys,
                    finalGamesToImport = finalGamesToImport,
                    duplicateCount = duplicateCount,
                    destinationMode = destinationMode,
                    onDestinationModeChanged = { destinationMode = it },
                    skipExistingDuplicates = skipExistingDuplicates,
                    onSkipExistingDuplicatesChanged = { skipExistingDuplicates = it },
                    selectionMap = selectionMap,
                    isImporting = isImporting,
                    onChangeFile = { parseResult = null },
                    onConfirmImport = {
                        if (finalGamesToImport.isNotEmpty()) {
                            isImporting = true
                            onImportConfirmed(finalGamesToImport) { success ->
                                isImporting = false
                                if (!success) {
                                    lastErrorMessage = "L'importation a échoué. Veuillez réessayer."
                                }
                            }
                        } else {
                            Toast.makeText(context, "Aucun jeu sélectionné pour l'import.", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }
        }
    }
}
