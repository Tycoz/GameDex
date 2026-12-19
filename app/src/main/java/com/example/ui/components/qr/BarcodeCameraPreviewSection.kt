package com.example.ui.components.qr

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.EmeraldMint
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "BarcodeCameraPreview"

/**
 * Real-time offline CameraX + bundled ML Kit EAN/UPC barcode scanner.
 * Ensures strict lifecycle cleanup for CameraProvider, BarcodeScanner, executor, and every ImageProxy.
 */
@Composable
internal fun BarcodeCameraPreviewSection(
    isScanningActive: Boolean,
    onBarcodeDetected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var isTorchEnabled by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Turn off torch automatically when scanner pauses
    LaunchedEffect(isScanningActive, boundCamera) {
        if (!isScanningActive && isTorchEnabled) {
            runCatching { boundCamera?.cameraControl?.enableTorch(false) }
            isTorchEnabled = false
        }
    }

    if (!hasCameraPermission) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            modifier = modifier
                .fillMaxWidth()
                .testTag("barcode_camera_permission_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.QrCodeScanner,
                    contentDescription = null,
                    tint = BrandPrimary,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Autorisation caméra requise",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Autorisez la caméra pour scanner instantanément les codes-barres EAN/UPC de vos boîtes, même 100 % hors ligne.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary, contentColor = Color.White),
                    modifier = Modifier.testTag("btn_grant_barcode_camera")
                ) {
                    Text("Autoriser la caméra", fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    val currentOnBarcodeDetected by rememberUpdatedState(onBarcodeDetected)
    val currentIsScanningActive by rememberUpdatedState(isScanningActive)
    val detectionGate = remember { AtomicBoolean(false) }

    // Reset detection lock whenever scanning resumes
    LaunchedEffect(isScanningActive) {
        if (isScanningActive) {
            detectionGate.set(false)
        }
    }

    val previewView = remember(context) {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    DisposableEffect(lifecycleOwner, previewView) {
        val analysisExecutor = Executors.newSingleThreadExecutor()
        val scannerOptions = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E
            )
            .build()
        val barcodeScanner = BarcodeScanning.getClient(scannerOptions)
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val mainExecutor = ContextCompat.getMainExecutor(context)
        var cameraProvider: ProcessCameraProvider? = null
        var isDisposed = false

        cameraProviderFuture.addListener({
            if (isDisposed) return@addListener
            try {
                val provider = cameraProviderFuture.get()
                cameraProvider = provider

                val preview = Preview.Builder()
                    .build()
                    .also { it.surfaceProvider = previewView.surfaceProvider }

                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
                    analyzeBarcodeFrame(
                        imageProxy = imageProxy,
                        barcodeScanner = barcodeScanner,
                        isScanningActive = { currentIsScanningActive },
                        detectionGate = detectionGate,
                        onDetected = { code ->
                            mainExecutor.execute {
                                if (!isDisposed) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    currentOnBarcodeDetected(code)
                                }
                            }
                        }
                    )
                }

                provider.unbindAll()
                val camera = provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageAnalysis
                )
                boundCamera = camera
                cameraError = null
            } catch (e: Exception) {
                Log.e(TAG, "Unable to bind CameraX barcode scanner", e)
                cameraError = "Impossible d'initialiser la caméra arrière sur cet appareil."
            }
        }, mainExecutor)

        onDispose {
            isDisposed = true
            runCatching { boundCamera?.cameraControl?.enableTorch(false) }
            boundCamera = null
            runCatching { cameraProvider?.unbindAll() }
            runCatching { barcodeScanner.close() }
            runCatching { analysisExecutor.shutdown() }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.Black)
                .testTag("barcode_camera_preview_box")
        ) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )

            // Barcode aiming reticle overlay
            BarcodeReticleOverlay(
                isActive = isScanningActive,
                modifier = Modifier.fillMaxSize()
            )

            // Top overlay row: Offline badge + Torch toggle button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black.copy(alpha = 0.62f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.OfflineBolt,
                            contentDescription = null,
                            tint = EmeraldMint,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isScanningActive) "Hors ligne • EAN / UPC" else "Lecture en pause",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }

                val hasFlash = boundCamera?.cameraInfo?.hasFlashUnit() == true
                if (hasFlash) {
                    IconButton(
                        onClick = {
                            val next = !isTorchEnabled
                            runCatching {
                                boundCamera?.cameraControl?.enableTorch(next)
                                isTorchEnabled = next
                            }
                        },
                        modifier = Modifier.testTag("btn_barcode_torch_toggle")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isTorchEnabled) BrandPrimary else Color.Black.copy(alpha = 0.62f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isTorchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                contentDescription = if (isTorchEnabled) "Éteindre la torche" else "Allumer la torche",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Bottom subtle instruction inside viewfinder
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.Black.copy(alpha = 0.58f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
            ) {
                Text(
                    text = if (isScanningActive) {
                        "Placez le code-barres EAN/UPC dans le cadre"
                    } else {
                        "Code détecté — vérifiez le résultat ci-dessous"
                    },
                    fontSize = 11.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }

        cameraError?.let { errorMsg ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = errorMsg,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalGetImage::class)
private fun analyzeBarcodeFrame(
    imageProxy: androidx.camera.core.ImageProxy,
    barcodeScanner: com.google.mlkit.vision.barcode.BarcodeScanner,
    isScanningActive: () -> Boolean,
    detectionGate: AtomicBoolean,
    onDetected: (String) -> Unit
) {
    if (!isScanningActive() || detectionGate.get()) {
        imageProxy.close()
        return
    }
    val mediaImage = imageProxy.image
    if (mediaImage == null) {
        imageProxy.close()
        return
    }

    try {
        val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        barcodeScanner.process(inputImage)
            .addOnSuccessListener { barcodes ->
                val rawValue = barcodes.firstNotNullOfOrNull { barcode ->
                    barcode.rawValue?.trim()?.takeIf { it.isNotEmpty() }
                }
                if (rawValue != null && isScanningActive() && detectionGate.compareAndSet(false, true)) {
                    onDetected(rawValue)
                }
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "ML Kit barcode scan frame error: ${e.message}")
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
    } catch (e: Exception) {
        Log.w(TAG, "Failed to process camera frame: ${e.message}")
        imageProxy.close()
    }
}

@Composable
private fun BarcodeReticleOverlay(
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val frameColor = if (isActive) EmeraldMint else Color.White.copy(alpha = 0.55f)
    Canvas(modifier = modifier) {
        val rectWidth = size.width * 0.78f
        val rectHeight = size.height * 0.44f
        val left = (size.width - rectWidth) / 2f
        val top = (size.height - rectHeight) / 2f
        val right = left + rectWidth
        val bottom = top + rectHeight
        val cornerLen = 22.dp.toPx()
        val strokeW = 3.dp.toPx()

        // Dimmed outside veil
        val veilColor = Color.Black.copy(alpha = 0.36f)
        drawRect(veilColor, Offset.Zero, Size(size.width, top))
        drawRect(veilColor, Offset(0f, bottom), Size(size.width, size.height - bottom))
        drawRect(veilColor, Offset(0f, top), Size(left, rectHeight))
        drawRect(veilColor, Offset(right, top), Size(size.width - right, rectHeight))

        // Subtle inner guide outline
        drawRoundRect(
            color = frameColor.copy(alpha = 0.30f),
            topLeft = Offset(left, top),
            size = Size(rectWidth, rectHeight),
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
            style = Stroke(width = 1.dp.toPx())
        )

        // Four crisp corner brackets
        val corners = listOf(
            // Top-left
            Offset(left, top + cornerLen) to Offset(left, top),
            Offset(left, top) to Offset(left + cornerLen, top),
            // Top-right
            Offset(right - cornerLen, top) to Offset(right, top),
            Offset(right, top) to Offset(right, top + cornerLen),
            // Bottom-left
            Offset(left, bottom - cornerLen) to Offset(left, bottom),
            Offset(left, bottom) to Offset(left + cornerLen, bottom),
            // Bottom-right
            Offset(right - cornerLen, bottom) to Offset(right, bottom),
            Offset(right, bottom) to Offset(right, bottom - cornerLen)
        )
        corners.forEach { (start, end) ->
            drawLine(
                color = frameColor,
                start = start,
                end = end,
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }

        // Center horizontal laser guide line when actively scanning
        if (isActive) {
            val midY = top + rectHeight / 2f
            drawLine(
                color = EmeraldMint.copy(alpha = 0.75f),
                start = Offset(left + 12.dp.toPx(), midY),
                end = Offset(right - 12.dp.toPx(), midY),
                strokeWidth = 1.75.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}
