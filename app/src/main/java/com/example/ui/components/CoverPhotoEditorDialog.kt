package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.BrandPrimary
import com.example.util.CropGeometry
import com.example.util.CropRect
import com.example.util.GameCoverCropUtil
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Full-screen Google Photos-style manual crop & straighten editor.
 * Supports:
 * - Direct touch dragging on all 4 corners, 4 edges, and box interior
 * - Fine straighten dial (-45°..+45°) with corner-fill auto-zoom
 * - 90° left/right rotation, horizontal mirror flip, smart auto-crop frame snap, and 1-tap reset
 */
@Composable
fun CoverPhotoEditorDialog(
    initialBitmap: Bitmap,
    onDismiss: () -> Unit,
    onConfirm: (Bitmap) -> Unit,
    confirmLabel: String = "Enregistrer"
) {
    // Working oriented bitmap (after 90° steps and mirror flips)
    var orientedBitmap by remember(initialBitmap) { mutableStateOf(initialBitmap) }
    var cropRect by remember(initialBitmap) { mutableStateOf(CropRect()) }
    var fineAngleDegrees by remember(initialBitmap) { mutableFloatStateOf(0f) }
    var quarterTurns by remember(initialBitmap) { mutableIntStateOf(0) }
    var isMirrored by remember(initialBitmap) { mutableStateOf(false) }
    var isRotatingDial by remember { mutableStateOf(false) }

    val outputW = (cropRect.width * orientedBitmap.width).roundToInt().coerceAtLeast(1)
    val outputH = (cropRect.height * orientedBitmap.height).roundToInt().coerceAtLeast(1)

    val hasModifications = !cropRect.isFullImage ||
        abs(fineAngleDegrees) > 0.1f ||
        quarterTurns != 0 ||
        isMirrored

    // Google Photos-inspired studio accent (soft luminous blue-indigo on pure black canvas)
    val studioAccent = Color(0xFFA8C7FA)
    val studioAccentOn = Color(0xFF062E6F)
    val studioSurface = Color(0xFF1E1F22)
    val studioChipBg = Color(0xFF2D2F34)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .statusBarsPadding()
                .testTag("cover_photo_editor_dialog")
        ) {
            // Top bar: Close | Output size pill | Enregistrer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("btn_close_crop_editor")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Annuler le recadrage",
                        tint = Color.White
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = studioSurface
                ) {
                    Text(
                        text = "$outputW × $outputH px",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                Button(
                    onClick = {
                        val finalBitmap = GameCoverCropUtil.applyCropAndTransform(
                            source = orientedBitmap,
                            fineAngleDegrees = fineAngleDegrees,
                            cropRect = cropRect
                        )
                        onConfirm(finalBitmap)
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (hasModifications) studioAccent else studioChipBg,
                        contentColor = if (hasModifications) studioAccentOn else Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("btn_confirm_crop_editor")
                ) {
                    Text(
                        text = confirmLabel,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Main interactive crop workspace
            InteractiveCropCanvas(
                bitmap = orientedBitmap,
                cropRect = cropRect,
                fineAngleDegrees = fineAngleDegrees,
                lockedAspect = null,
                isRotatingDial = isRotatingDial,
                onCropRectChange = { cropRect = it },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )

            // Bottom studio control deck (Straighten dial + Quick actions) with safe-area bottom clearance
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0E0F12))
                    .navigationBarsPadding()
                    .padding(top = 10.dp, bottom = 28.dp)
            ) {
                // Fine angle straighten ruler (-45°..+45°)
                StraightenAngleRuler(
                    angleDegrees = fineAngleDegrees,
                    accentColor = studioAccent,
                    onAngleChange = { fineAngleDegrees = it },
                    onDraggingChange = { isRotatingDial = it },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Quick tools row: -90°, +90°, Miroir, Auto, Réinitialiser
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioToolIconButton(
                            icon = Icons.AutoMirrored.Filled.RotateLeft,
                            label = "-90°",
                            contentDescription = "Pivoter à gauche de 90 degrés",
                            testTag = "btn_rotate_left",
                            onClick = {
                                orientedBitmap = GameCoverCropUtil.rotateBitmap(orientedBitmap, -90f)
                                quarterTurns = (quarterTurns + 3) % 4
                                cropRect = CropGeometry.rotateCropRect90(cropRect, clockwise = false)
                            }
                        )

                        StudioToolIconButton(
                            icon = Icons.AutoMirrored.Filled.RotateRight,
                            label = "+90°",
                            contentDescription = "Pivoter à droite de 90 degrés",
                            testTag = "btn_rotate_right",
                            onClick = {
                                orientedBitmap = GameCoverCropUtil.rotateBitmap(orientedBitmap, 90f)
                                quarterTurns = (quarterTurns + 1) % 4
                                cropRect = CropGeometry.rotateCropRect90(cropRect, clockwise = true)
                            }
                        )

                        StudioToolIconButton(
                            icon = Icons.Default.Flip,
                            label = "Miroir",
                            contentDescription = "Retourner horizontalement",
                            testTag = "btn_flip_horizontal",
                            onClick = {
                                orientedBitmap = GameCoverCropUtil.flipBitmapHorizontal(orientedBitmap)
                                isMirrored = !isMirrored
                                cropRect = CropGeometry.flipCropRectHorizontal(cropRect)
                            }
                        )

                        StudioToolIconButton(
                            icon = Icons.Default.AutoAwesome,
                            label = "Auto",
                            contentDescription = "Détecter automatiquement les bords de la jaquette",
                            testTag = "btn_auto_crop_smart",
                            tint = BrandPrimary,
                            onClick = {
                                fineAngleDegrees = 0f
                                cropRect = GameCoverCropUtil.detectAutoCropRect(orientedBitmap)
                            }
                        )
                    }

                    // Google Photos-style "Réinitialiser" pill
                    OutlinedButton(
                        onClick = {
                            orientedBitmap = initialBitmap
                            cropRect = CropRect()
                            fineAngleDegrees = 0f
                            quarterTurns = 0
                            isMirrored = false
                        },
                        enabled = hasModifications,
                        shape = CircleShape,
                        border = BorderStroke(
                            1.dp,
                            if (hasModifications) studioAccent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.18f)
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("btn_reset_editor")
                    ) {
                        Text(
                            text = "Réinitialiser",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (hasModifications) studioAccent else Color.White.copy(alpha = 0.35f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioToolIconButton(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
    tint: Color = Color.White
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick
            )
            .semantics { this.contentDescription = contentDescription }
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            color = Color.White.copy(alpha = 0.8f),
            fontWeight = FontWeight.Medium
        )
    }
}
