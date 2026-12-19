package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.ai.BarcodeOnlineLookupService
import com.example.ai.GameImageRecognitionService
import com.example.data.model.GameItem
import com.example.data.storage.GameCoverStorage
import com.example.ui.components.qr.BarcodeCameraPreviewSection
import com.example.ui.components.qr.BarcodeLookupVerdictCard
import com.example.ui.components.qr.BarcodeOnlineUiState
import com.example.ui.components.qr.PhotoScanCaptureSection
import com.example.ui.components.qr.PhotoScanDemoPresetsSection
import com.example.ui.components.qr.PhotoScanErrorFallbackCard
import com.example.ui.components.qr.PhotoScanRecognizedGameCard
import com.example.ui.theme.BrandPrimary
import com.example.util.BarcodeLookupResult
import com.example.util.BarcodeLookupUtil
import com.example.util.CameraPhotoHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ScanMode {
    BARCODE_OFFLINE,
    PHOTO_AI
}

/**
 * Dual-mode game scanner sheet supporting:
 * 1. Offline EAN/UPC barcode scanning via bundled ML Kit + instant local library verification.
 * 2. Photo / AI recognition for covers and cartridges.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoScanDialog(
    onDismiss: () -> Unit,
    onGameScanned: (GameItem) -> Unit,
    allGames: List<GameItem> = emptyList(),
    initialMode: ScanMode = ScanMode.BARCODE_OFFLINE,
    defaultIsWishlist: Boolean = false,
    onOpenGameDetail: (GameItem) -> Unit = {},
    onTransferWishlistToCollection: (GameItem) -> Unit = {},
    onRequestOnlineScrape: (barcode: String) -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Mode selector state
    var scanMode by remember(initialMode) { mutableStateOf(initialMode) }

    // Offline barcode scan state + automatic online fallback state
    var barcodeLookupResult by remember { mutableStateOf<BarcodeLookupResult?>(null) }
    var barcodeOnlineState by remember { mutableStateOf<BarcodeOnlineUiState>(BarcodeOnlineUiState.Idle) }
    var pendingScannedBarcode by remember { mutableStateOf<String?>(null) }

    // Automatically resolve scanned barcode online ONLY when absent from local Collection/Wishlist
    LaunchedEffect(barcodeLookupResult) {
        val lookup = barcodeLookupResult
        if (lookup is BarcodeLookupResult.NotFound && lookup.barcode.isNotBlank()) {
            barcodeOnlineState = BarcodeOnlineUiState.Loading
            val onlineResult = BarcodeOnlineLookupService.lookupByBarcode(lookup.barcode)
            barcodeOnlineState = BarcodeOnlineUiState.Resolved(onlineResult)
        } else {
            barcodeOnlineState = BarcodeOnlineUiState.Idle
        }
    }

    // Photo / AI recognition state
    var rawCapturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isAnalyzingPhoto by remember { mutableStateOf(false) }
    var recognizedGame by remember { mutableStateOf<GameItem?>(null) }
    var photoAiError by remember { mutableStateOf<String?>(null) }
    var isEditingCoverPhoto by remember { mutableStateOf(false) }
    var editorInitialBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isCropBeforeAnalysis by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    fun analyzePhoto(bitmap: Bitmap, preserveUserCrop: Boolean) {
        capturedBitmap = bitmap
        photoAiError = null
        recognizedGame = null
        isAnalyzingPhoto = true
        coroutineScope.launch {
            try {
                val result = GameImageRecognitionService.recognizeGameFromPhoto(
                    context = context,
                    bitmap = bitmap,
                    preserveUserCrop = preserveUserCrop
                )
                if (result.isSuccess) {
                    recognizedGame = result.getOrNull()
                } else {
                    photoAiError = result.exceptionOrNull()?.message
                        ?: "Impossible d'identifier le jeu sur cette photo."
                }
            } finally {
                isAnalyzingPhoto = false
            }
        }
    }

    fun openEditorForNewCapture(bitmap: Bitmap) {
        rawCapturedBitmap = bitmap
        capturedBitmap = bitmap
        editorInitialBitmap = bitmap
        isCropBeforeAnalysis = true
        isEditingCoverPhoto = true
    }

    fun applyDemoPreset(presetKey: String) {
        val item = GameImageRecognitionService.getDemoRecognitionItem(presetKey)
        val bmp = capturedBitmap
        if (bmp != null) {
            coroutineScope.launch {
                val savedUrl = withContext(Dispatchers.IO) {
                    GameCoverStorage.saveCoverBitmap(context, bmp, item.title)
                }
                recognizedGame = if (savedUrl.isNotBlank()) item.copy(coverUrl = savedUrl) else item
                photoAiError = null
            }
        } else {
            recognizedGame = item
            photoAiError = null
        }
    }

    fun openCoverEditor() {
        val currentBitmap = rawCapturedBitmap ?: capturedBitmap
        if (currentBitmap != null) {
            editorInitialBitmap = currentBitmap
            isCropBeforeAnalysis = false
            isEditingCoverPhoto = true
        } else {
            val cover = recognizedGame?.coverUrl ?: return
            coroutineScope.launch {
                val loaded = withContext(Dispatchers.IO) {
                    GameCoverStorage.loadBitmapFromCoverUrl(context, cover)
                }
                if (loaded != null) {
                    editorInitialBitmap = loaded
                    isCropBeforeAnalysis = false
                    isEditingCoverPhoto = true
                }
            }
        }
    }

    // Launchers for Photo / AI mode
    val takePhotoPreviewFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            openEditorForNewCapture(bitmap)
        }
    }

    val takeFullPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            coroutineScope.launch {
                val bitmap = withContext(Dispatchers.IO) {
                    GameImageRecognitionService.uriToBitmap(context, uri)
                }
                if (bitmap != null) {
                    openEditorForNewCapture(bitmap)
                } else {
                    photoAiError = "Impossible de charger la photo capturée."
                }
            }
        }
    }

    fun launchCameraCapture() {
        val uri = CameraPhotoHelper.createTempPhotoUri(context)
        if (uri != null) {
            pendingCameraUri = uri
            takeFullPhotoLauncher.launch(uri)
        } else {
            takePhotoPreviewFallbackLauncher.launch(null)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            Toast.makeText(
                context,
                "L'autorisation caméra est requise pour prendre une photo.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun requestCameraAndCapture() {
        val hasCameraPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasCameraPermission) {
            launchCameraCapture()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val bitmap = withContext(Dispatchers.IO) {
                    GameImageRecognitionService.uriToBitmap(context, uri)
                }
                if (bitmap != null) {
                    openEditorForNewCapture(bitmap)
                } else {
                    photoAiError = "Impossible de charger l'image sélectionnée."
                }
            }
        }
    }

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
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .testTag("import_game_modal_sheet")
        ) {
            // Unified Scanner Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(BrandPrimary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (scanMode == ScanMode.BARCODE_OFFLINE) {
                                Icons.Default.QrCodeScanner
                            } else {
                                Icons.Default.CameraAlt
                            },
                            contentDescription = null,
                            tint = BrandPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (scanMode == ScanMode.BARCODE_OFFLINE) {
                                "Scanner un code-barres"
                            } else {
                                "Scanner par photo"
                            },
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (scanMode == ScanMode.BARCODE_OFFLINE) {
                                "Vérification instantanée hors ligne (EAN / UPC)"
                            } else {
                                "Pochette, boîte ou cartouche identifiée par IA"
                            },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Fermer")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Mode Switcher: Code-barres (Hors ligne) vs Photo / IA
            ScanModeSelector(
                selectedMode = scanMode,
                onSelectMode = { mode ->
                    scanMode = mode
                    if (mode == ScanMode.BARCODE_OFFLINE) {
                        barcodeLookupResult = null
                        barcodeOnlineState = BarcodeOnlineUiState.Idle
                        pendingScannedBarcode = null
                    }
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (scanMode == ScanMode.BARCODE_OFFLINE) {
                BarcodeCameraPreviewSection(
                    isScanningActive = barcodeLookupResult == null,
                    onBarcodeDetected = { rawCode ->
                        pendingScannedBarcode = null
                        barcodeLookupResult = BarcodeLookupUtil.lookup(rawCode, allGames)
                    }
                )

                barcodeLookupResult?.let { lookup ->
                    Spacer(modifier = Modifier.height(14.dp))
                    BarcodeLookupVerdictCard(
                        result = lookup,
                        onlineState = barcodeOnlineState,
                        onOpenGameDetail = { game ->
                            onDismiss()
                            onOpenGameDetail(game)
                        },
                        onTransferWishlistToCollection = { game ->
                            onDismiss()
                            onTransferWishlistToCollection(game)
                        },
                        onAddGameToCollection = { game ->
                            onGameScanned(game.copy(isWishlist = false))
                            onDismiss()
                        },
                        onAddGameToWishlist = { game ->
                            onGameScanned(game.copy(isWishlist = true))
                            onDismiss()
                        },
                        onSwitchToPhotoAi = { barcode ->
                            pendingScannedBarcode = barcode
                            barcodeLookupResult = null
                            barcodeOnlineState = BarcodeOnlineUiState.Idle
                            scanMode = ScanMode.PHOTO_AI
                        },
                        onScanAnother = {
                            pendingScannedBarcode = null
                            barcodeLookupResult = null
                            barcodeOnlineState = BarcodeOnlineUiState.Idle
                        }
                    )
                }
            } else {
                PhotoScanCaptureSection(
                    isAnalyzingPhoto = isAnalyzingPhoto,
                    onDismiss = onDismiss,
                    onTakePhoto = { requestCameraAndCapture() },
                    onPickPhoto = {
                        pickPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    showHeader = false
                )

                // Error message display with smart fallback
                val currentError = photoAiError
                if (currentError != null && !isAnalyzingPhoto) {
                    PhotoScanErrorFallbackCard(
                        photoAiError = currentError,
                        hasCapturedBitmap = capturedBitmap != null,
                        onOpenCoverEditor = { openCoverEditor() },
                        onUseCroppedPhotoFallback = {
                            val sourceBitmap = capturedBitmap ?: return@PhotoScanErrorFallbackCard
                            coroutineScope.launch {
                                val savedUrl = withContext(Dispatchers.IO) {
                                    GameCoverStorage.saveCoverBitmap(context, sourceBitmap, "Nouveau Jeu")
                                }
                                val fallbackGame = GameItem(
                                    title = "",
                                    platform = "Nintendo Switch",
                                    barcode = pendingScannedBarcode.orEmpty(),
                                    coverUrl = savedUrl,
                                    isWishlist = defaultIsWishlist,
                                    notes = "Jaquette issue de la photo recadrée par l'application"
                                )
                                onGameScanned(fallbackGame)
                                onDismiss()
                            }
                        }
                    )
                }

                // Display Recognized Game Card
                recognizedGame?.let { game ->
                    PhotoScanRecognizedGameCard(
                        game = game,
                        capturedBitmap = capturedBitmap,
                        onOpenCoverEditor = { openCoverEditor() },
                        onConfirmImport = { confirmedGame ->
                            val preservedBarcode = confirmedGame.barcode.ifBlank { pendingScannedBarcode.orEmpty() }
                            onGameScanned(
                                confirmedGame.copy(
                                    barcode = preservedBarcode,
                                    isWishlist = defaultIsWishlist
                                )
                            )
                            onDismiss()
                        }
                    )
                }

                if (BuildConfig.DEBUG) {
                    PhotoScanDemoPresetsSection(
                        onSelectPreset = { presetKey -> applyDemoPreset(presetKey) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    if (isEditingCoverPhoto) {
        val bitmapToEdit = editorInitialBitmap ?: capturedBitmap
        if (bitmapToEdit != null) {
            val shouldAnalyzeAfterCrop = isCropBeforeAnalysis
            CoverPhotoEditorDialog(
                initialBitmap = bitmapToEdit,
                confirmLabel = if (shouldAnalyzeAfterCrop) "Valider" else "Enregistrer",
                onDismiss = {
                    isEditingCoverPhoto = false
                    editorInitialBitmap = null
                    isCropBeforeAnalysis = false
                },
                onConfirm = { editedBitmap ->
                    capturedBitmap = editedBitmap
                    isEditingCoverPhoto = false
                    editorInitialBitmap = null
                    isCropBeforeAnalysis = false
                    if (shouldAnalyzeAfterCrop) {
                        analyzePhoto(editedBitmap, preserveUserCrop = true)
                    } else {
                        val targetTitle = recognizedGame?.title ?: "photo_scan"
                        coroutineScope.launch {
                            val savedUrl = withContext(Dispatchers.IO) {
                                GameCoverStorage.saveCoverBitmap(
                                    context,
                                    editedBitmap,
                                    targetTitle
                                )
                            }
                            if (recognizedGame != null && savedUrl.isNotBlank()) {
                                recognizedGame = recognizedGame?.copy(coverUrl = savedUrl)
                            }
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun ScanModeSelector(
    selectedMode: ScanMode,
    onSelectMode: (ScanMode) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ScanModeTab(
                label = "Code-barres",
                icon = Icons.Default.QrCodeScanner,
                selected = selectedMode == ScanMode.BARCODE_OFFLINE,
                onClick = { onSelectMode(ScanMode.BARCODE_OFFLINE) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("scan_mode_barcode")
            )
            ScanModeTab(
                label = "Photo / IA",
                icon = Icons.Default.CameraAlt,
                selected = selectedMode == ScanMode.PHOTO_AI,
                onClick = { onSelectMode(ScanMode.PHOTO_AI) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("scan_mode_photo")
            )
        }
    }
}

@Composable
private fun ScanModeTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) BrandPrimary else Color.Transparent,
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Backwards compatibility alias for PhotoScanDialog.
 */
@Composable
fun QrScanDialog(
    onDismiss: () -> Unit,
    onGameScanned: (GameItem) -> Unit,
    allGames: List<GameItem> = emptyList(),
    initialMode: ScanMode = ScanMode.BARCODE_OFFLINE,
    defaultIsWishlist: Boolean = false,
    onOpenGameDetail: (GameItem) -> Unit = {},
    onTransferWishlistToCollection: (GameItem) -> Unit = {},
    onRequestOnlineScrape: (barcode: String) -> Unit = {}
) {
    PhotoScanDialog(
        onDismiss = onDismiss,
        onGameScanned = onGameScanned,
        allGames = allGames,
        initialMode = initialMode,
        defaultIsWishlist = defaultIsWishlist,
        onOpenGameDetail = onOpenGameDetail,
        onTransferWishlistToCollection = onTransferWishlistToCollection,
        onRequestOnlineScrape = onRequestOnlineScrape
    )
}
