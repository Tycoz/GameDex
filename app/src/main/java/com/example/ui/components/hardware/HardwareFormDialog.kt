package com.example.ui.components.hardware

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ai.GameImageRecognitionService
import com.example.data.model.HardwareItem
import com.example.data.storage.GameCoverStorage
import com.example.ui.components.ConsolePickerSheet
import com.example.ui.components.CoverPhotoEditorDialog
import com.example.ui.theme.HardwareTeal
import com.example.ui.theme.HardwareTealLight
import com.example.ui.theme.LocalIsDarkTheme
import com.example.util.CameraPhotoHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HardwareFormDialog(
    initialHardware: HardwareItem?,
    onDismiss: () -> Unit,
    onSave: (HardwareItem) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val formState = rememberHardwareFormState(initialHardware = initialHardware)
    val isDark = LocalIsDarkTheme.current
    val tealAccent = if (isDark) HardwareTealLight else HardwareTeal

    var isConsolePickerOpen by remember { mutableStateOf(false) }
    var photoToEdit by remember { mutableStateOf<Bitmap?>(null) }
    var pendingPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val previewFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            photoToEdit = bitmap
        }
    }

    val fullCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingPhotoUri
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

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val bitmap = withContext(Dispatchers.IO) {
                    GameImageRecognitionService.uriToBitmap(context, uri)
                }
                if (bitmap != null) {
                    photoToEdit = bitmap
                } else {
                    Toast.makeText(context, "Impossible de charger l'image sélectionnée.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun launchCamera() {
        val uri = CameraPhotoHelper.createTempPhotoUri(context)
        if (uri != null) {
            pendingPhotoUri = uri
            fullCameraLauncher.launch(uri)
        } else {
            previewFallbackLauncher.launch(null)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCamera()
        } else {
            Toast.makeText(
                context,
                "L'autorisation caméra est requise pour prendre une photo.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun requestCameraAndCapture() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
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
                .testTag("hardware_form_bottom_sheet")
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DevicesOther,
                        contentDescription = null,
                        tint = tealAccent
                    )
                    Text(
                        text = if (formState.isEditing) "Modifier le matériel" else "Ajouter un matériel",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("hardware_form_close")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Fermer")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            HardwareFormIdentitySection(
                formState = formState,
                onOpenConsolePicker = { isConsolePickerOpen = true },
                onTakePhoto = { requestCameraAndCapture() },
                onPickGalleryPhoto = {
                    galleryPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onAdjustPhoto = {
                    coroutineScope.launch {
                        val loaded = withContext(Dispatchers.IO) {
                            GameCoverStorage.loadBitmapFromCoverUrl(context, formState.photoUri)
                        }
                        if (loaded != null) {
                            photoToEdit = loaded
                        } else {
                            Toast.makeText(context, "Impossible de recharger la photo actuelle.", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            HardwareFormDetailsSection(formState = formState)

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    formState.validateAndBuildHardware()?.let(onSave)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = HardwareTeal,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("hardware_form_submit_button")
            ) {
                Text(
                    text = if (formState.isEditing) "Enregistrer les modifications" else "Ajouter à l'inventaire matériel",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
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
                val targetName = "hw_${formState.name.ifBlank { "hardware" }}"
                photoToEdit = null
                coroutineScope.launch {
                    val savedUri = withContext(Dispatchers.IO) {
                        GameCoverStorage.saveCoverBitmap(context, editedBitmap, targetName)
                    }
                    if (savedUri.isNotBlank()) {
                        formState.photoUri = savedUri
                        Toast.makeText(context, "Photo enregistrée avec succès !", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }
}
