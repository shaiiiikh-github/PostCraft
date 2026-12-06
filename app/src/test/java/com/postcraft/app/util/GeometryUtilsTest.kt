package com.postcraft.app.util

import com.postcraft.app.domain.BackgroundSource
import com.postcraft.app.domain.TextLayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeometryUtilsTest {

    @Test
    fun `center crop fills portrait canvas from landscape photo without empty margin`() {
        val metrics = GeometryUtils.computePhotoMetrics(
            photoWidth = 4000,
            photoHeight = 3000,
            canvasWidth = 1080f,
            canvasHeight = 1920f,
            photo = BackgroundSource.Photo("content://sample")
        )
        assertTrue(metrics.scaledHeight >= 1920f - 0.1f)
        assertTrue(metrics.scaledWidth >= 1080f - 0.1f)
        assertEquals(0f, metrics.excessY, 0.1f)
        assertTrue(metrics.excessX > 0f)
        assertEquals(0f, metrics.translateY, 0.1f)
    }

    @Test
    fun `panX at extremes keeps photo covering left and right canvas edges`() {
        val leftPanned = GeometryUtils.computePhotoMetrics(
            photoWidth = 2000,
            photoHeight = 1000,
            canvasWidth = 1080f,
            canvasHeight = 1080f,
            photo = BackgroundSource.Photo("content://sample", scale = 1f, panX = 1f, panY = 0f)
        )
        // Left edge aligned to 0 when panX = +1f
        assertEquals(0f, leftPanned.translateX, 0.1f)

        val rightPanned = GeometryUtils.computePhotoMetrics(
            photoWidth = 2000,
            photoHeight = 1000,
            canvasWidth = 1080f,
            canvasHeight = 1080f,
            photo = BackgroundSource.Photo("content://sample", scale = 1f, panX = -1f, panY = 0f)
        )
        // Right edge aligned to canvasWidth when panX = -1f
        assertEquals(1080f, rightPanned.translateX + rightPanned.scaledWidth, 0.1f)
    }

    @Test
    fun `hitTestLayer respects rotation and scale`() {
        val layer = TextLayer(
            id = "t1",
            text = "TEST",
            centerX = 0f,
            centerY = 0f,
            scale = 1.5f,
            rotationDegrees = 90f
        )
        // Canvas 1000x1000, box 200x40 rotated 90deg -> effective half-width=30, half-height=150
        assertTrue(
            GeometryUtils.hitTestLayer(
                px = 500f,
                py = 620f,
                layer = layer,
                canvasWidth = 1000f,
                canvasHeight = 1000f,
                boxWidth = 200f,
                boxHeight = 40f
            )
        )
        assertFalse(
            GeometryUtils.hitTestLayer(
                px = 620f,
                py = 500f,
                layer = layer,
                canvasWidth = 1000f,
                canvasHeight = 1000f,
                boxWidth = 200f,
                boxHeight = 40f
            )
        )
    }
}
