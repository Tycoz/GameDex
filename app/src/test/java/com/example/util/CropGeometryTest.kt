package com.example.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

class CropGeometryTest {

    @Test
    fun autoZoomForRotation_zeroAndSquare45AndSymmetry() {
        assertEquals(1f, CropGeometry.autoZoomForRotation(1000f, 800f, 0f), 0.0001f)
        assertEquals(sqrt(2f), CropGeometry.autoZoomForRotation(500f, 500f, 45f), 0.001f)
        val pos = CropGeometry.autoZoomForRotation(1600f, 900f, 22f)
        val neg = CropGeometry.autoZoomForRotation(1600f, 900f, -22f)
        assertEquals(pos, neg, 0.0001f)
        assertTrue(pos > 1.3f)
    }

    @Test
    fun fitAspectRatio_centersCorrectlyForSquareAndWidescreen() {
        val imageAspect = 4f / 3f

        val square = CropGeometry.fitAspectRatio(imageAspect, 1f)
        assertEquals(0f, square.top, 0.001f)
        assertEquals(1f, square.bottom, 0.001f)
        assertEquals(0.75f, square.width, 0.001f)
        assertEquals(0.125f, square.left, 0.001f)
        assertEquals(0.875f, square.right, 0.001f)

        val wide = CropGeometry.fitAspectRatio(imageAspect, 16f / 9f)
        assertEquals(0f, wide.left, 0.001f)
        assertEquals(1f, wide.right, 0.001f)
        assertEquals(0.75f, wide.height, 0.001f)
    }

    @Test
    fun resizeCropRect_freeformClampsToBoundsAndMinSize() {
        val initial = CropRect(0.2f, 0.2f, 0.8f, 0.8f)

        val moved = CropGeometry.resizeCropRect(
            rect = initial,
            handle = CropHandle.MOVE,
            dxNorm = 0.5f,
            dyNorm = -0.5f,
            imageAspect = 1f,
            lockedAspect = null
        )
        assertEquals(0.4f, moved.left, 0.001f)
        assertEquals(1.0f, moved.right, 0.001f)
        assertEquals(0.0f, moved.top, 0.001f)
        assertEquals(0.6f, moved.bottom, 0.001f)

        val shrunken = CropGeometry.resizeCropRect(
            rect = initial,
            handle = CropHandle.TOP_LEFT,
            dxNorm = 0.9f,
            dyNorm = 0.9f,
            imageAspect = 1f,
            lockedAspect = null,
            minSizeNorm = 0.15f
        )
        assertTrue(shrunken.width >= 0.149f)
        assertTrue(shrunken.height >= 0.149f)
        assertEquals(0.8f, shrunken.right, 0.001f)
        assertEquals(0.8f, shrunken.bottom, 0.001f)
    }

    @Test
    fun resizeCropRect_lockedAspectPreservesPixelAspectOnCornersAndEdges() {
        val imageAspect = 4f / 3f
        val targetAspect = 3f / 4f
        val start = CropGeometry.fitAspectRatio(imageAspect, targetAspect)

        val handles = listOf(
            CropHandle.TOP_LEFT to (0.08f to 0.06f),
            CropHandle.TOP_RIGHT to (-0.07f to 0.09f),
            CropHandle.BOTTOM_LEFT to (0.05f to -0.08f),
            CropHandle.BOTTOM_RIGHT to (-0.1f to -0.1f),
            CropHandle.LEFT to (0.06f to 0f),
            CropHandle.RIGHT to (-0.06f to 0f),
            CropHandle.TOP to (0f to 0.1f),
            CropHandle.BOTTOM to (0f to -0.1f)
        )

        for ((handle, delta) in handles) {
            val resized = CropGeometry.resizeCropRect(
                rect = start,
                handle = handle,
                dxNorm = delta.first,
                dyNorm = delta.second,
                imageAspect = imageAspect,
                lockedAspect = targetAspect
            )
            assertTrue("Left in bounds for $handle", resized.left >= -0.001f)
            assertTrue("Top in bounds for $handle", resized.top >= -0.001f)
            assertTrue("Right in bounds for $handle", resized.right <= 1.001f)
            assertTrue("Bottom in bounds for $handle", resized.bottom <= 1.001f)
            val actualPixelAspect = (resized.width * imageAspect) / resized.height
            assertEquals("Aspect preserved for $handle", targetAspect, actualPixelAspect, 0.01f)
        }
    }

    @Test
    fun rotateAndFlipCropRect_areInvertible() {
        val original = CropRect(0.1f, 0.2f, 0.6f, 0.9f)

        var rotated = original
        repeat(4) {
            rotated = CropGeometry.rotateCropRect90(rotated, clockwise = true)
        }
        assertEquals(original.left, rotated.left, 0.0001f)
        assertEquals(original.top, rotated.top, 0.0001f)
        assertEquals(original.right, rotated.right, 0.0001f)
        assertEquals(original.bottom, rotated.bottom, 0.0001f)

        val flippedTwice = CropGeometry.flipCropRectHorizontal(
            CropGeometry.flipCropRectHorizontal(original)
        )
        assertEquals(original.left, flippedTwice.left, 0.0001f)
        assertEquals(original.right, flippedTwice.right, 0.0001f)
    }
}
