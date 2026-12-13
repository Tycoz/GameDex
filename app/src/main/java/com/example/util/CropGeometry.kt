package com.example.util

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Normalized crop rectangle in [0f..1f] image coordinates.
 */
data class CropRect(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f
) {
    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)

    val isFullImage: Boolean
        get() = left <= 0.002f && top <= 0.002f && right >= 0.998f && bottom >= 0.998f

    fun normalized(): CropRect {
        val l = left.coerceIn(0f, 1f)
        val t = top.coerceIn(0f, 1f)
        val r = right.coerceIn(l, 1f)
        val b = bottom.coerceIn(t, 1f)
        return CropRect(l, t, r, b)
    }
}

enum class CropHandle {
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    TOP,
    BOTTOM,
    LEFT,
    RIGHT,
    MOVE
}

/**
 * Aspect ratio presets modeled after Google Photos.
 * ratio == null -> Freeform
 * ratio < 0f -> Lock to original image aspect ratio
 * ratio > 0f -> Fixed width/height ratio
 */
enum class CoverAspectRatioPreset(
    val label: String,
    val ratio: Float?,
    val subtitle: String
) {
    FREE("Libre", null, "Manuel"),
    ORIGINAL("Origine", -1f, "Taille d'origine"),
    SQUARE("Carré", 1f, "1:1"),
    RATIO_3_4("3:4", 3f / 4f, "Switch / PS / Xbox"),
    RATIO_4_3("4:3", 4f / 3f, "SNES / N64 / Rétro"),
    RATIO_2_3("2:3", 2f / 3f, "Boîtier DVD"),
    RATIO_3_2("3:2", 3f / 2f, "Photo"),
    RATIO_4_5("4:5", 4f / 5f, "Portrait"),
    RATIO_5_4("5:4", 5f / 4f, "Paysage"),
    RATIO_9_16("9:16", 9f / 16f, "Vertical"),
    RATIO_16_9("16:9", 16f / 9f, "Large");

    fun resolvedAspect(imageAspect: Float): Float? {
        val safeImageAspect = imageAspect.coerceAtLeast(0.05f)
        return when {
            ratio == null -> null
            ratio < 0f -> safeImageAspect
            else -> ratio
        }
    }
}

/**
 * Pure Kotlin geometry math for interactive Google Photos-style crop & straighten.
 */
object CropGeometry {

    const val DEFAULT_MIN_SIZE_NORM = 0.12f

    /**
     * Exact minimum uniform zoom factor needed so that rotating an image of size (w, h)
     * by [angleDegrees] around its center leaves zero empty black corners inside the upright frame.
     */
    fun autoZoomForRotation(
        imageWidth: Float,
        imageHeight: Float,
        angleDegrees: Float
    ): Float {
        if (abs(angleDegrees) < 0.01f) return 1f
        val rad = Math.toRadians(abs(angleDegrees).toDouble())
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        val w = imageWidth.coerceAtLeast(1f)
        val h = imageHeight.coerceAtLeast(1f)
        return max(c + (h / w) * s, c + (w / h) * s).coerceAtLeast(1f)
    }

    /**
     * Computes the largest centered crop rectangle matching [targetAspect] (width / height in pixels)
     * inside an image of aspect ratio [imageAspect].
     */
    fun fitAspectRatio(
        imageAspect: Float,
        targetAspect: Float
    ): CropRect {
        val safeImageAspect = imageAspect.coerceAtLeast(0.05f)
        val safeTargetAspect = targetAspect.coerceAtLeast(0.05f)
        // Normalized width / normalized height = targetAspect / imageAspect
        val normRatio = safeTargetAspect / safeImageAspect
        val rectW: Float
        val rectH: Float
        if (normRatio >= 1f) {
            rectW = 1f
            rectH = (1f / normRatio).coerceIn(0.05f, 1f)
        } else {
            rectH = 1f
            rectW = normRatio.coerceIn(0.05f, 1f)
        }
        val left = (1f - rectW) / 2f
        val top = (1f - rectH) / 2f
        return CropRect(
            left = left,
            top = top,
            right = left + rectW,
            bottom = top + rectH
        )
    }

    /**
     * Updates [rect] in response to dragging [handle] by normalized delta ([dxNorm], [dyNorm]).
     * Enforces image bounds [0f..1f], minimum crop dimensions, and optional [lockedAspect].
     */
    fun resizeCropRect(
        rect: CropRect,
        handle: CropHandle,
        dxNorm: Float,
        dyNorm: Float,
        imageAspect: Float,
        lockedAspect: Float?,
        minSizeNorm: Float = DEFAULT_MIN_SIZE_NORM
    ): CropRect {
        val safeRect = rect.normalized()
        val safeImageAspect = imageAspect.coerceAtLeast(0.05f)

        if (handle == CropHandle.MOVE) {
            val w = safeRect.width
            val h = safeRect.height
            val newLeft = (safeRect.left + dxNorm).coerceIn(0f, (1f - w).coerceAtLeast(0f))
            val newTop = (safeRect.top + dyNorm).coerceIn(0f, (1f - h).coerceAtLeast(0f))
            return CropRect(
                left = newLeft,
                top = newTop,
                right = (newLeft + w).coerceAtMost(1f),
                bottom = (newTop + h).coerceAtMost(1f)
            )
        }

        if (lockedAspect == null || lockedAspect <= 0f) {
            return resizeFreeform(safeRect, handle, dxNorm, dyNorm, minSizeNorm)
        }

        return resizeLockedAspect(
            rect = safeRect,
            handle = handle,
            dxNorm = dxNorm,
            dyNorm = dyNorm,
            normRatio = (lockedAspect / safeImageAspect).coerceAtLeast(0.05f),
            minSizeNorm = minSizeNorm
        )
    }

    private fun resizeFreeform(
        rect: CropRect,
        handle: CropHandle,
        dx: Float,
        dy: Float,
        minSize: Float
    ): CropRect {
        var l = rect.left
        var t = rect.top
        var r = rect.right
        var b = rect.bottom
        val minW = minSize.coerceIn(0.05f, 0.9f)
        val minH = minSize.coerceIn(0.05f, 0.9f)

        when (handle) {
            CropHandle.TOP_LEFT -> {
                l = (l + dx).coerceIn(0f, (r - minW).coerceAtLeast(0f))
                t = (t + dy).coerceIn(0f, (b - minH).coerceAtLeast(0f))
            }
            CropHandle.TOP_RIGHT -> {
                r = (r + dx).coerceIn((l + minW).coerceAtMost(1f), 1f)
                t = (t + dy).coerceIn(0f, (b - minH).coerceAtLeast(0f))
            }
            CropHandle.BOTTOM_LEFT -> {
                l = (l + dx).coerceIn(0f, (r - minW).coerceAtLeast(0f))
                b = (b + dy).coerceIn((t + minH).coerceAtMost(1f), 1f)
            }
            CropHandle.BOTTOM_RIGHT -> {
                r = (r + dx).coerceIn((l + minW).coerceAtMost(1f), 1f)
                b = (b + dy).coerceIn((t + minH).coerceAtMost(1f), 1f)
            }
            CropHandle.LEFT -> {
                l = (l + dx).coerceIn(0f, (r - minW).coerceAtLeast(0f))
            }
            CropHandle.RIGHT -> {
                r = (r + dx).coerceIn((l + minW).coerceAtMost(1f), 1f)
            }
            CropHandle.TOP -> {
                t = (t + dy).coerceIn(0f, (b - minH).coerceAtLeast(0f))
            }
            CropHandle.BOTTOM -> {
                b = (b + dy).coerceIn((t + minH).coerceAtMost(1f), 1f)
            }
            CropHandle.MOVE -> Unit
        }
        return CropRect(l, t, r, b)
    }

    private fun resizeLockedAspect(
        rect: CropRect,
        handle: CropHandle,
        dxNorm: Float,
        dyNorm: Float,
        normRatio: Float,
        minSizeNorm: Float
    ): CropRect {
        // w = h * normRatio
        val minH = max(minSizeNorm, minSizeNorm / normRatio).coerceAtMost(min(1f, 1f / normRatio))

        return when (handle) {
            CropHandle.TOP_LEFT -> {
                val anchorX = rect.right
                val anchorY = rect.bottom
                val rawW = (anchorX - (rect.left + dxNorm)).coerceAtLeast(0f)
                val rawH = (anchorY - (rect.top + dyNorm)).coerceAtLeast(0f)
                val maxH = min(anchorY, anchorX / normRatio)
                val projectedH = ((rawW * normRatio + rawH) / (normRatio * normRatio + 1f))
                    .coerceIn(min(minH, maxH), maxH)
                val w = (projectedH * normRatio).coerceAtMost(anchorX)
                CropRect(anchorX - w, anchorY - projectedH, anchorX, anchorY)
            }
            CropHandle.TOP_RIGHT -> {
                val anchorX = rect.left
                val anchorY = rect.bottom
                val rawW = ((rect.right + dxNorm) - anchorX).coerceAtLeast(0f)
                val rawH = (anchorY - (rect.top + dyNorm)).coerceAtLeast(0f)
                val maxH = min(anchorY, (1f - anchorX) / normRatio)
                val projectedH = ((rawW * normRatio + rawH) / (normRatio * normRatio + 1f))
                    .coerceIn(min(minH, maxH), maxH)
                val w = (projectedH * normRatio).coerceAtMost(1f - anchorX)
                CropRect(anchorX, anchorY - projectedH, anchorX + w, anchorY)
            }
            CropHandle.BOTTOM_LEFT -> {
                val anchorX = rect.right
                val anchorY = rect.top
                val rawW = (anchorX - (rect.left + dxNorm)).coerceAtLeast(0f)
                val rawH = ((rect.bottom + dyNorm) - anchorY).coerceAtLeast(0f)
                val maxH = min(1f - anchorY, anchorX / normRatio)
                val projectedH = ((rawW * normRatio + rawH) / (normRatio * normRatio + 1f))
                    .coerceIn(min(minH, maxH), maxH)
                val w = (projectedH * normRatio).coerceAtMost(anchorX)
                CropRect(anchorX - w, anchorY, anchorX, anchorY + projectedH)
            }
            CropHandle.BOTTOM_RIGHT -> {
                val anchorX = rect.left
                val anchorY = rect.top
                val rawW = ((rect.right + dxNorm) - anchorX).coerceAtLeast(0f)
                val rawH = ((rect.bottom + dyNorm) - anchorY).coerceAtLeast(0f)
                val maxH = min(1f - anchorY, (1f - anchorX) / normRatio)
                val projectedH = ((rawW * normRatio + rawH) / (normRatio * normRatio + 1f))
                    .coerceIn(min(minH, maxH), maxH)
                val w = (projectedH * normRatio).coerceAtMost(1f - anchorX)
                CropRect(anchorX, anchorY, anchorX + w, anchorY + projectedH)
            }
            CropHandle.LEFT -> {
                val anchorX = rect.right
                val centerY = (rect.top + rect.bottom) / 2f
                val maxHalfH = min(centerY, 1f - centerY)
                val maxH = min(maxHalfH * 2f, anchorX / normRatio)
                val targetW = (anchorX - (rect.left + dxNorm)).coerceAtLeast(0f)
                val h = (targetW / normRatio).coerceIn(min(minH, maxH), maxH)
                val w = (h * normRatio).coerceAtMost(anchorX)
                CropRect(anchorX - w, centerY - h / 2f, anchorX, centerY + h / 2f)
            }
            CropHandle.RIGHT -> {
                val anchorX = rect.left
                val centerY = (rect.top + rect.bottom) / 2f
                val maxHalfH = min(centerY, 1f - centerY)
                val maxH = min(maxHalfH * 2f, (1f - anchorX) / normRatio)
                val targetW = ((rect.right + dxNorm) - anchorX).coerceAtLeast(0f)
                val h = (targetW / normRatio).coerceIn(min(minH, maxH), maxH)
                val w = (h * normRatio).coerceAtMost(1f - anchorX)
                CropRect(anchorX, centerY - h / 2f, anchorX + w, centerY + h / 2f)
            }
            CropHandle.TOP -> {
                val anchorY = rect.bottom
                val centerX = (rect.left + rect.right) / 2f
                val maxHalfW = min(centerX, 1f - centerX)
                val maxH = min(anchorY, (maxHalfW * 2f) / normRatio)
                val h = (anchorY - (rect.top + dyNorm)).coerceIn(min(minH, maxH), maxH)
                val w = (h * normRatio).coerceAtMost(maxHalfW * 2f)
                CropRect(centerX - w / 2f, anchorY - h, centerX + w / 2f, anchorY)
            }
            CropHandle.BOTTOM -> {
                val anchorY = rect.top
                val centerX = (rect.left + rect.right) / 2f
                val maxHalfW = min(centerX, 1f - centerX)
                val maxH = min(1f - anchorY, (maxHalfW * 2f) / normRatio)
                val h = ((rect.bottom + dyNorm) - anchorY).coerceIn(min(minH, maxH), maxH)
                val w = (h * normRatio).coerceAtMost(maxHalfW * 2f)
                CropRect(centerX - w / 2f, anchorY, centerX + w / 2f, anchorY + h)
            }
            CropHandle.MOVE -> rect
        }
    }

    /**
     * Rotates a normalized [CropRect] when the underlying image rotates by +90° or -90°.
     */
    fun rotateCropRect90(rect: CropRect, clockwise: Boolean): CropRect {
        val r = rect.normalized()
        return if (clockwise) {
            CropRect(
                left = 1f - r.bottom,
                top = r.left,
                right = 1f - r.top,
                bottom = r.right
            )
        } else {
            CropRect(
                left = r.top,
                top = 1f - r.right,
                right = r.bottom,
                bottom = 1f - r.left
            )
        }
    }

    /**
     * Mirrors a normalized [CropRect] horizontally.
     */
    fun flipCropRectHorizontal(rect: CropRect): CropRect {
        val r = rect.normalized()
        return CropRect(
            left = 1f - r.right,
            top = r.top,
            right = 1f - r.left,
            bottom = r.bottom
        )
    }
}
