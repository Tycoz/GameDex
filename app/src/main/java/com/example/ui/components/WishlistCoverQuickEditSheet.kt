package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ai.GameImageRecognitionService
import com.example.data.model.GameItem
import com.example.data.storage.GameCoverStorage
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.EmeraldMint
import com.example.util.CameraPhotoHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Quick action sheet triggered when tapping a Wishlist game's cover thumbnail.
 * Lets the user immediately crop the current cover, capture/pick a replacement photo
 * (routed directly into CoverPhotoEditorDialog), or open the full game detail/edit sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WishlistCoverQuickEditSheet(
    game: GameItem,
    onDismiss: () -> Unit,
    onCoverUpdated: (newCoverUrl: String) -> Unit,
    onOpenGameDetail: () -> Unit,
    onOpenEditForm: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val platformColor = remember(game.platform) { getPlatformColor(game.platform) }

    var bitmapForCrop by remember(game.id) { mutableStateOf<Bitmap?>(null) }
    var isLoadingBitmap by remember(game.id) { mutableStateOf(false) }
    var pendingPhotoUri by remember(game.id) { mutableStateOf<Uri?>(null) }

    val photoPreviewFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            bitmapForCrop = bitmap
        }
    }

    val fullPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingPhotoUri
        if (success && uri != null) {
            coroutineScope.launch {
                isLoadingBitmap = true
                val bitmap = withContext(Dispatchers.IO) {
                    GameImageRecognitionService.uriToBitmap(context, uri)
                }
                isLoadingBitmap = false
                if (bitmap != null) {
                    bitmapForCrop = bitmap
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
                isLoadingBitmap = true
                val bitmap = withContext(Dispatchers.IO) {
                    GameImageRecognitionService.uriToBitmap(context, uri)
                }
                isLoadingBitmap = false
                if (bitmap != null) {
                    bitmapForCrop = bitmap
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
            fullPhotoLauncher.launch(uri)
        } else {
            photoPreviewFallbackLauncher.launch(null)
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

    val coverRequest = remember(context, game.coverUrl) {
        if (game.coverUrl.isNotBlank()) {
            ImageRequest.Builder(context)
                .data(game.coverUrl)
                .crossfade(true)
                .build()
        } else null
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
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("wishlist_cover_quick_edit_sheet")
        ) {
            // Header with thumbnail preview
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 44.dp, height = 58.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(platformColor.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (coverRequest != null) {
                            AsyncImage(
                                model = coverRequest,
                                contentDescription = "Jaquette ${game.title}",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.SportsEsports,
                                contentDescription = null,
                                tint = platformColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Jaquette du jeu",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${game.title} • ${game.platform}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Fermer")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (isLoadingBitmap) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = BrandPrimary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Chargement de la jaquette...",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (game.coverUrl.isNotBlank()) {
                        CoverQuickActionRow(
                            icon = Icons.Default.Crop,
                            title = "Recadrer / Ajuster la jaquette",
                            subtitle = "Ouvrir l'éditeur de recadrage et de rotation",
                            accentColor = EmeraldMint,
                            testTag = "btn_quick_crop_existing_cover",
                            onClick = {
                                coroutineScope.launch {
                                    isLoadingBitmap = true
                                    val loaded = withContext(Dispatchers.IO) {
                                        GameCoverStorage.loadBitmapFromCoverUrl(context, game.coverUrl)
                                    }
                                    isLoadingBitmap = false
                                    if (loaded != null) {
                                        bitmapForCrop = loaded
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "Impossible de charger cette image. Choisissez une nouvelle photo.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        )
                    }

                    CoverQuickActionRow(
                        icon = Icons.Default.CameraAlt,
                        title = "Prendre une nouvelle photo",
                        subtitle = "Photographier la jaquette puis la recadrer",
                        accentColor = BrandPrimary,
                        testTag = "btn_quick_capture_cover",
                        onClick = {
                            val hasPermission = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPermission) {
                                launchCamera()
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        }
                    )

                    CoverQuickActionRow(
                        icon = Icons.Default.PhotoLibrary,
                        title = "Importer depuis la galerie",
                        subtitle = "Sélectionner une image puis la recadrer",
                        accentColor = AmberGold,
                        testTag = "btn_quick_pick_gallery_cover",
                        onClick = {
                            galleryPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )

                    CoverQuickActionRow(
                        icon = Icons.Default.Edit,
                        title = "Modifier la fiche / Scrapper",
                        subtitle = "Rechercher une autre jaquette ou éditer le jeu",
                        accentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        testTag = "btn_quick_edit_game_form",
                        onClick = {
                            onDismiss()
                            onOpenEditForm()
                        }
                    )

                    CoverQuickActionRow(
                        icon = Icons.Default.SportsEsports,
                        title = "Voir la fiche détaillée",
                        subtitle = "Afficher la jaquette en grand et toutes les infos",
                        accentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        testTag = "btn_quick_open_game_detail",
                        onClick = {
                            onDismiss()
                            onOpenGameDetail()
                        }
                    )
                }
            }
        }
    }

    bitmapForCrop?.let { sourceBitmap ->
        CoverPhotoEditorDialog(
            initialBitmap = sourceBitmap,
            confirmLabel = "Enregistrer",
            onDismiss = { bitmapForCrop = null },
            onConfirm = { croppedBitmap ->
                bitmapForCrop = null
                coroutineScope.launch {
                    val savedUri = withContext(Dispatchers.IO) {
                        GameCoverStorage.saveCoverBitmap(context, croppedBitmap, game.title)
                    }
                    if (savedUri.isNotBlank()) {
                        onCoverUpdated(savedUri)
                        onDismiss()
                    } else {
                        Toast.makeText(
                            context,
                            "Erreur lors de l'enregistrement de la jaquette.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        )
    }
}

@Composable
private fun CoverQuickActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accentColor.copy(alpha = 0.14f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
