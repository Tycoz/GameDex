package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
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
import com.example.ai.GameScraperService
import com.example.data.model.GameItem
import com.example.data.storage.GameCoverStorage
import com.example.ui.components.form.GameFormCollectorTrackingSection
import com.example.ui.components.form.GameFormGradingAndValuationSection
import com.example.ui.components.form.GameFormHeaderSection
import com.example.ui.components.form.GameFormIdentitySection
import com.example.ui.components.form.GameFormMetadataSection
import com.example.ui.components.form.GameFormPhysicalDetailsSection
import com.example.ui.components.form.rememberGameFormState
import com.example.util.CameraPhotoHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameFormDialog(
    initialGame: GameItem?,
    onDismiss: () -> Unit,
    onSave: (GameItem) -> Unit,
    defaultIsWishlist: Boolean = false
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val formState = rememberGameFormState(
        initialGame = initialGame,
        defaultIsWishlist = defaultIsWishlist
    )

    var isQrScannerOpen by remember { mutableStateOf(false) }
    var isConsolePickerOpen by remember { mutableStateOf(false) }
    var isScrapingInline by remember { mutableStateOf(false) }
    var photoToEdit by remember { mutableStateOf<Bitmap?>(null) }
    var pendingCoverPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val directCoverPhotoPreviewFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            photoToEdit = bitmap
        }
    }

    val directCoverFullPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCoverPhotoUri
        if (success && uri != null) {
            coroutineScope.launch {
                val bitmap = withContext(Dispatchers.IO) {
                    GameImageRecognitionService.uriToBitmap(context, uri)
                }
                if (bitmap != null) {
                    photoToEdit = bitmap
                } else {
                    Toast.makeText(context, "Impossible de charger la photo.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun launchDirectCoverCamera() {
        val uri = CameraPhotoHelper.createTempPhotoUri(context)
        if (uri != null) {
            pendingCoverPhotoUri = uri
            directCoverFullPhotoLauncher.launch(uri)
        } else {
            directCoverPhotoPreviewFallbackLauncher.launch(null)
        }
    }

    val coverCameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchDirectCoverCamera()
        } else {
            Toast.makeText(
                context,
                "L'autorisation caméra est requise pour prendre une photo.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun requestCoverCameraAndCapture() {
        val hasCameraPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasCameraPermission) {
            launchDirectCoverCamera()
        } else {
            coverCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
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
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("game_form_bottom_sheet")
        ) {
            GameFormHeaderSection(
                formState = formState,
                onDismiss = onDismiss,
                onOpenQrScanner = { isQrScannerOpen = true }
            )

            Spacer(modifier = Modifier.height(16.dp))

            GameFormIdentitySection(
                formState = formState,
                isScrapingInline = isScrapingInline,
                onScrapeInline = {
                    if (formState.title.isBlank()) {
                        Toast.makeText(context, "Saisissez d'abord un nom de jeu pour lancer le scraping.", Toast.LENGTH_SHORT).show()
                    } else {
                        isScrapingInline = true
                        coroutineScope.launch {
                            try {
                                val result = GameScraperService.scrapeGame(formState.title, formState.platform)
                                result.onSuccess { data ->
                                    formState.applyScrapedFields(
                                        scrapedTitle = data.title,
                                        scrapedPlatform = data.platform,
                                        scrapedPublisher = data.publisher,
                                        scrapedReleaseYear = data.releaseYear,
                                        scrapedCoverUrl = data.coverUrl,
                                        scrapedGenre = data.genre,
                                        scrapedFormat = data.format,
                                        scrapedEstimatedValue = data.estimatedValue,
                                        scrapedDescription = data.description
                                    )
                                    Toast.makeText(
                                        context,
                                        "Scraping réussi : Jaquette, cote PriceCharting (${String.format(Locale.FRANCE, "%.2f €", data.estimatedValue)}), ${data.platform} !",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }.onFailure { err ->
                                    Toast.makeText(context, "Scraping : ${err.localizedMessage}", Toast.LENGTH_SHORT).show()
                                }
                            } finally {
                                isScrapingInline = false
                            }
                        }
                    }
                },
                onTakeCoverPhoto = { requestCoverCameraAndCapture() },
                onAdjustCoverPhoto = {
                    coroutineScope.launch {
                        val loaded = withContext(Dispatchers.IO) {
                            GameCoverStorage.loadBitmapFromCoverUrl(context, formState.coverUrl)
                        }
                        if (loaded != null) {
                            photoToEdit = loaded
                        } else {
                            Toast.makeText(context, "Prenez une photo pour recadrer et réorienter la jaquette.", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onOpenConsolePicker = { isConsolePickerOpen = true }
            )

            Spacer(modifier = Modifier.height(12.dp))

            GameFormMetadataSection(formState = formState)

            Spacer(modifier = Modifier.height(12.dp))

            GameFormPhysicalDetailsSection(formState = formState)

            if (!formState.isWishlist) {
                Spacer(modifier = Modifier.height(12.dp))
                GameFormCollectorTrackingSection(formState = formState)
            }

            Spacer(modifier = Modifier.height(16.dp))

            GameFormGradingAndValuationSection(
                formState = formState,
                onSubmit = {
                    formState.validateAndBuildGame()?.let(onSave)
                }
            )

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    if (isQrScannerOpen) {
        QrScanDialog(
            onDismiss = { isQrScannerOpen = false },
            onGameScanned = { scannedGame ->
                formState.applyScannedGame(scannedGame)
                isQrScannerOpen = false
            }
        )
    }

    if (isConsolePickerOpen) {
        ConsolePickerSheet(
            selectedPlatformName = formState.platform,
            onDismiss = { isConsolePickerOpen = false },
            onConsoleSelected = { console ->
                formState.applyConsole(console)
            }
        )
    }

    photoToEdit?.let { bitmap ->
        CoverPhotoEditorDialog(
            initialBitmap = bitmap,
            onDismiss = { photoToEdit = null },
            onConfirm = { editedBitmap ->
                val targetTitle = formState.title.ifBlank { "game" }
                photoToEdit = null
                coroutineScope.launch {
                    val savedUrl = withContext(Dispatchers.IO) {
                        GameCoverStorage.saveCoverBitmap(context, editedBitmap, targetTitle)
                    }
                    if (savedUrl.isNotBlank()) {
                        formState.coverUrl = savedUrl
                        Toast.makeText(context, "Jaquette recadrée et réorientée avec succès !", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }
}
