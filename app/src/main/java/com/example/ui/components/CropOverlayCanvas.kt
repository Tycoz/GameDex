package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.CropGeometry
import com.example.util.CropHandle
import com.example.util.CropRect
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Interactive WYSIWYG crop viewport modeled after Google Photos:
 * - Renders the photo with real-time straighten angle and corner-fill auto-zoom.
 * - Dark scrim outside the active crop frame.
 * - Rule-of-thirds grid (brighter while dragging or rotating).
 * - Draggable corners (white circles + L-brackets), edges, and interior pan.
 */
@Composable
fun InteractiveCropCanvas(
    bitmap: Bitmap,
    cropRect: CropRect,
    fineAngleDegrees: Float,
    lockedAspect: Float?,
    isRotatingDial: Boolean,
    onCropRectChange: (CropRect) -> Unit,
    modifier: Modifier = Modifier
) {
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    val imageWidth = bitmap.width.coerceAtLeast(1).toFloat()
    val imageHeight = bitmap.height.coerceAtLeast(1).toFloat()
    val imageAspect = imageWidth / imageHeight
    val autoZoom = remember(imageWidth, imageHeight, fineAngleDegrees) {
        CropGeometry.autoZoomForRotation(imageWidth, imageHeight, fineAngleDegrees)
    }

    var activeHandle by remember { mutableStateOf<CropHandle?>(null) }

    val latestCropRect by rememberUpdatedState(cropRect)
    val latestLockedAspect by rememberUpdatedState(lockedAspect)
    val latestImageAspect by rememberUpdatedState(imageAspect)
    val latestOnCropChange by rememberUpdatedState(onCropRectChange)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("interactive_crop_canvas")
    ) {
        val density = LocalDensity.current
        val containerW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val containerH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val marginPx = with(density) { 24.dp.toPx() }
        val availW = (containerW - marginPx * 2f).coerceAtLeast(48f)
        val availH = (containerH - marginPx * 2f).coerceAtLeast(48f)

        val displayW: Float
        val displayH: Float
        if (availW / availH > imageAspect) {
            displayH = availH
            displayW = displayH * imageAspect
        } else {
            displayW = availW
            displayH = displayW / imageAspect
        }

        val imgLeft = (containerW - displayW) / 2f
        val imgTop = (containerH - displayH) / 2f

        val displayWDp = with(density) { displayW.toDp() }
        val displayHDp = with(density) { displayH.toDp() }
        val cornerHitRadiusPx = with(density) { 36.dp.toPx() }
        val edgeHitThresholdPx = with(density) { 26.dp.toPx() }

        // Layer 1: Fitted, clipped photo with exact WYSIWYG rotation + auto-zoom
        Box(
            modifier = Modifier
                .offset { IntOffset(imgLeft.roundToInt(), imgTop.roundToInt()) }
                .size(width = displayWDp, height = displayHDp)
                .clipToBounds()
        ) {
            Image(
                bitmap = imageBitmap,
                contentDescription = "Photo à recadrer",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationZ = fineAngleDegrees
                        scaleX = autoZoom
                        scaleY = autoZoom
                    }
            )
        }

        // Layer 2: Scrim, crop frame, rule-of-thirds grid, corner/edge handles & drag gestures
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .semantics { contentDescription = "Zone interactive de recadrage manuel" }
                .pointerInput(displayW, displayH, imgLeft, imgTop) {
                    detectDragGestures(
                        onDragStart = { startOffset ->
                            val r = latestCropRect
                            val lPx = imgLeft + r.left * displayW
                            val tPx = imgTop + r.top * displayH
                            val rPx = imgLeft + r.right * displayW
                            val bPx = imgTop + r.bottom * displayH

                            activeHandle = detectCropHandle(
                                touch = startOffset,
                                left = lPx,
                                top = tPx,
                                right = rPx,
                                bottom = bPx,
                                cornerRadius = cornerHitRadiusPx,
                                edgeThreshold = edgeHitThresholdPx
                            )
                        },
                        onDragEnd = { activeHandle = null },
                        onDragCancel = { activeHandle = null },
                        onDrag = { change, dragAmount ->
                            val handle = activeHandle ?: return@detectDragGestures
                            change.consume()
                            val dxNorm = dragAmount.x / displayW.coerceAtLeast(1f)
                            val dyNorm = dragAmount.y / displayH.coerceAtLeast(1f)
                            val updated = CropGeometry.resizeCropRect(
                                rect = latestCropRect,
                                handle = handle,
                                dxNorm = dxNorm,
                                dyNorm = dyNorm,
                                imageAspect = latestImageAspect,
                                lockedAspect = latestLockedAspect
                            )
                            latestOnCropChange(updated)
                        }
                    )
                }
        ) {
            val lPx = imgLeft + cropRect.left * displayW
            val tPx = imgTop + cropRect.top * displayH
            val rPx = imgLeft + cropRect.right * displayW
            val bPx = imgTop + cropRect.bottom * displayH
            val cropW = (rPx - lPx).coerceAtLeast(1f)
            val cropH = (bPx - tPx).coerceAtLeast(1f)
            val imgRight = imgLeft + displayW
            val imgBottom = imgTop + displayH

            // Dark translucent scrim outside the crop box (clipped to image bounds)
            val scrimColor = Color.Black.copy(alpha = 0.62f)
            // Top scrim
            if (tPx > imgTop) {
                drawRect(
                    color = scrimColor,
                    topLeft = Offset(imgLeft, imgTop),
                    size = Size(displayW, (tPx - imgTop).coerceAtLeast(0f))
                )
            }
            // Bottom scrim
            if (imgBottom > bPx) {
                drawRect(
                    color = scrimColor,
                    topLeft = Offset(imgLeft, bPx),
                    size = Size(displayW, (imgBottom - bPx).coerceAtLeast(0f))
                )
            }
            // Left scrim
            if (lPx > imgLeft) {
                drawRect(
                    color = scrimColor,
                    topLeft = Offset(imgLeft, tPx),
                    size = Size((lPx - imgLeft).coerceAtLeast(0f), cropH)
                )
            }
            // Right scrim
            if (imgRight > rPx) {
                drawRect(
                    color = scrimColor,
                    topLeft = Offset(rPx, tPx),
                    size = Size((imgRight - rPx).coerceAtLeast(0f), cropH)
                )
            }

            // Rule-of-thirds grid (3x3; denser while tilting)
            val isInteracting = activeHandle != null || isRotatingDial
            val gridAlpha = if (isInteracting) 0.58f else 0.22f
            val gridColor = Color.White.copy(alpha = gridAlpha)
            val gridStroke = 1.dp.toPx()

            for (i in 1..2) {
                val x = lPx + cropW * (i / 3f)
                drawLine(gridColor, Offset(x, tPx), Offset(x, bPx), strokeWidth = gridStroke)
                val y = tPx + cropH * (i / 3f)
                drawLine(gridColor, Offset(lPx, y), Offset(rPx, y), strokeWidth = gridStroke)
            }

            // Outer white crop border
            drawRect(
                color = Color.White.copy(alpha = 0.92f),
                topLeft = Offset(lPx, tPx),
                size = Size(cropW, cropH),
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Edge midpoint pill bars (subtle Google Photos side handles)
            val edgeBarLen = min(22.dp.toPx(), min(cropW, cropH) * 0.35f)
            val edgeBarThick = 3.dp.toPx()
            val edgeRadius = CornerRadius(edgeBarThick, edgeBarThick)
            val midX = (lPx + rPx) / 2f
            val midY = (tPx + bPx) / 2f

            // Top & Bottom edge bars
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(midX - edgeBarLen / 2f, tPx - edgeBarThick / 2f),
                size = Size(edgeBarLen, edgeBarThick),
                cornerRadius = edgeRadius
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(midX - edgeBarLen / 2f, bPx - edgeBarThick / 2f),
                size = Size(edgeBarLen, edgeBarThick),
                cornerRadius = edgeRadius
            )
            // Left & Right edge bars
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(lPx - edgeBarThick / 2f, midY - edgeBarLen / 2f),
                size = Size(edgeBarThick, edgeBarLen),
                cornerRadius = edgeRadius
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(rPx - edgeBarThick / 2f, midY - edgeBarLen / 2f),
                size = Size(edgeBarThick, edgeBarLen),
                cornerRadius = edgeRadius
            )

            // Corner L-brackets + Google Photos white circular corner dots
            val bracketLen = min(22.dp.toPx(), min(cropW, cropH) * 0.3f)
            val bracketStroke = 3.2.dp.toPx()
            val dotRadius = 5.5.dp.toPx()

            fun drawCornerBracket(cx: Float, cy: Float, dirX: Float, dirY: Float) {
                drawLine(
                    color = Color.White,
                    start = Offset(cx, cy),
                    end = Offset(cx + dirX * bracketLen, cy),
                    strokeWidth = bracketStroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White,
                    start = Offset(cx, cy),
                    end = Offset(cx, cy + dirY * bracketLen),
                    strokeWidth = bracketStroke,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = Color.White,
                    radius = dotRadius,
                    center = Offset(cx, cy)
                )
            }

            drawCornerBracket(lPx, tPx, 1f, 1f)
            drawCornerBracket(rPx, tPx, -1f, 1f)
            drawCornerBracket(lPx, bPx, 1f, -1f)
            drawCornerBracket(rPx, bPx, -1f, -1f)
        }
    }
}

private fun detectCropHandle(
    touch: Offset,
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    cornerRadius: Float,
    edgeThreshold: Float
): CropHandle? {
    val corners = listOf(
        CropHandle.TOP_LEFT to Offset(left, top),
        CropHandle.TOP_RIGHT to Offset(right, top),
        CropHandle.BOTTOM_LEFT to Offset(left, bottom),
        CropHandle.BOTTOM_RIGHT to Offset(right, bottom)
    )

    var bestCorner: CropHandle? = null
    var bestDist = cornerRadius
    for ((handle, pos) in corners) {
        val d = hypot(touch.x - pos.x, touch.y - pos.y)
        if (d <= bestDist) {
            bestDist = d
            bestCorner = handle
        }
    }
    if (bestCorner != null) return bestCorner

    val withinX = touch.x in (left - edgeThreshold)..(right + edgeThreshold)
    val withinY = touch.y in (top - edgeThreshold)..(bottom + edgeThreshold)

    val edgeCandidates = mutableListOf<Pair<CropHandle, Float>>()
    if (withinY && abs(touch.x - left) <= edgeThreshold) {
        edgeCandidates.add(CropHandle.LEFT to abs(touch.x - left))
    }
    if (withinY && abs(touch.x - right) <= edgeThreshold) {
        edgeCandidates.add(CropHandle.RIGHT to abs(touch.x - right))
    }
    if (withinX && abs(touch.y - top) <= edgeThreshold) {
        edgeCandidates.add(CropHandle.TOP to abs(touch.y - top))
    }
    if (withinX && abs(touch.y - bottom) <= edgeThreshold) {
        edgeCandidates.add(CropHandle.BOTTOM to abs(touch.y - bottom))
    }
    val closestEdge = edgeCandidates.minByOrNull { it.second }?.first
    if (closestEdge != null) return closestEdge

    if (touch.x in left..right && touch.y in top..bottom) {
        return CropHandle.MOVE
    }
    return null
}

/**
 * Interactive Google Photos-style straighten ruler (-45° to +45°).
 * Drag horizontally to tilt finely; double-tap to snap back to 0°.
 */
@Composable
fun StraightenAngleRuler(
    angleDegrees: Float,
    accentColor: Color,
    onAngleChange: (Float) -> Unit,
    onDraggingChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestAngle by rememberUpdatedState(angleDegrees)
    val latestOnChange by rememberUpdatedState(onAngleChange)
    val latestOnDragging by rememberUpdatedState(onDraggingChange)

    val roundedDisplay = angleDegrees.roundToInt()
    val angleLabel = when {
        roundedDisplay > 0 -> "+${roundedDisplay}°"
        else -> "${roundedDisplay}°"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("straighten_angle_ruler"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = angleLabel,
            color = if (abs(angleDegrees) > 0.1f) accentColor else Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .semantics { contentDescription = "Curseur d'inclinaison de la photo : $angleLabel" }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { latestOnChange(0f) }
                    )
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { latestOnDragging(true) },
                        onDragEnd = { latestOnDragging(false) },
                        onDragCancel = { latestOnDragging(false) },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val degreesPerPx = 90f / size.width.coerceAtLeast(1).toFloat()
                            val raw = (latestAngle - dragAmount.x * degreesPerPx * 1.15f)
                                .coerceIn(-45f, 45f)
                            val snapped = if (abs(raw) < 0.7f) 0f else raw
                            latestOnChange(snapped)
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerX = size.width / 2f
                val baselineY = size.height * 0.56f
                val pxPerDegree = size.width / 96f

                // Draw tick marks from -45° to +45° in 3° increments
                for (deg in -45..45 step 3) {
                    val x = centerX + (deg - angleDegrees) * pxPerDegree
                    if (x < 8f || x > size.width - 8f) continue

                    val distRatio = (abs(x - centerX) / (size.width / 2f)).coerceIn(0f, 1f)
                    val fade = (1f - distRatio * 0.72f).coerceIn(0.18f, 1f)

                    val isZero = deg == 0
                    val isMajor = deg % 15 == 0
                    val tickHeight = when {
                        isZero -> 16.dp.toPx()
                        isMajor -> 11.dp.toPx()
                        else -> 5.dp.toPx()
                    }
                    val tickColor = when {
                        isZero -> accentColor.copy(alpha = fade)
                        isMajor -> Color.White.copy(alpha = 0.85f * fade)
                        else -> Color.White.copy(alpha = 0.45f * fade)
                    }
                    val strokeW = if (isZero) 2.2.dp.toPx() else if (isMajor) 1.6.dp.toPx() else 1.2.dp.toPx()

                    drawLine(
                        color = tickColor,
                        start = Offset(x, baselineY - tickHeight / 2f),
                        end = Offset(x, baselineY + tickHeight / 2f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }

                // Fixed center triangle pointer at bottom (like Google Photos)
                val triSize = 5.5.dp.toPx()
                val triTopY = baselineY + 11.dp.toPx()
                val path = Path().apply {
                    moveTo(centerX, triTopY)
                    lineTo(centerX - triSize, triTopY + triSize * 1.25f)
                    lineTo(centerX + triSize, triTopY + triSize * 1.25f)
                    close()
                }
                drawPath(
                    path = path,
                    color = if (abs(angleDegrees) > 0.1f) accentColor else Color.White
                )
            }
        }
    }
}
