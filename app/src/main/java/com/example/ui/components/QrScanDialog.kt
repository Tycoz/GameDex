package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ai.GameImageRecognitionService
import com.example.data.model.GameItem
import com.example.data.storage.GameCoverStorage
import com.example.ui.components.qr.PhotoScanCaptureSection
import com.example.ui.components.qr.PhotoScanDemoPresetsSection
import com.example.ui.components.qr.PhotoScanErrorFallbackCard
import com.example.ui.components.qr.PhotoScanRecognizedGameCard
import com.example.util.CameraPhotoHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Dialog/Sheet for scanning and identifying games exclusively via photo (Cover / Cartridge) with AI.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoScanDialog(
    onDismiss: () -> Unit,
    onGameScanned: (GameItem) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // State for Photo recognition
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

    // Launchers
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
            PhotoScanCaptureSection(
                isAnalyzingPhoto = isAnalyzingPhoto,
                onDismiss = onDismiss,
                onTakePhoto = { requestCameraAndCapture() },
                onPickPhoto = {
                    pickPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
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
                                coverUrl = savedUrl,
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
                        onGameScanned(confirmedGame)
                        onDismiss()
                    }
                )
            }

            PhotoScanDemoPresetsSection(
                onSelectPreset = { presetKey -> applyDemoPreset(presetKey) }
            )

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

/**
 * Backwards compatibility alias for PhotoScanDialog.
 */
@Composable
fun QrScanDialog(
    onDismiss: () -> Unit,
    onGameScanned: (GameItem) -> Unit
) {
    PhotoScanDialog(onDismiss = onDismiss, onGameScanned = onGameScanned)
}
