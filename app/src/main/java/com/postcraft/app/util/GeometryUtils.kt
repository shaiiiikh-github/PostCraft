package com.postcraft.app.util

import android.graphics.Matrix
import com.postcraft.app.domain.BackgroundSource
import com.postcraft.app.domain.TextLayer
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

data class PhotoLayoutMetrics(
    val baseScale: Float,
    val effectiveScale: Float,
    val scaledWidth: Float,
    val scaledHeight: Float,
    val excessX: Float,
    val excessY: Float,
    val translateX: Float,
    val translateY: Float
)

object GeometryUtils {

    fun computePhotoMetrics(
        photoWidth: Int,
        photoHeight: Int,
        canvasWidth: Float,
        canvasHeight: Float,
        photo: BackgroundSource.Photo
    ): PhotoLayoutMetrics {
        if (photoWidth <= 0 || photoHeight <= 0 || canvasWidth <= 0f || canvasHeight <= 0f) {
            return PhotoLayoutMetrics(1f, 1f, canvasWidth, canvasHeight, 0f, 0f, 0f, 0f)
        }
        val pw = photoWidth.toFloat()
        val ph = photoHeight.toFloat()
        val baseScale = max(canvasWidth / pw, canvasHeight / ph)
        val effectiveScale = baseScale * photo.scale.coerceIn(1f, 6f)
        val scaledWidth = pw * effectiveScale
        val scaledHeight = ph * effectiveScale
        val excessX = max(0f, (scaledWidth - canvasWidth) / 2f)
        val excessY = max(0f, (scaledHeight - canvasHeight) / 2f)
        val clampedPanX = photo.panX.coerceIn(-1f, 1f)
        val clampedPanY = photo.panY.coerceIn(-1f, 1f)
        val tx = (canvasWidth - scaledWidth) / 2f + clampedPanX * excessX
        val ty = (canvasHeight - scaledHeight) / 2f + clampedPanY * excessY
        return PhotoLayoutMetrics(
            baseScale = baseScale,
            effectiveScale = effectiveScale,
            scaledWidth = scaledWidth,
            scaledHeight = scaledHeight,
            excessX = excessX,
            excessY = excessY,
            translateX = tx,
            translateY = ty
        )
    }

    fun buildPhotoMatrix(
        photoWidth: Int,
        photoHeight: Int,
        canvasWidth: Float,
        canvasHeight: Float,
        photo: BackgroundSource.Photo
    ): Matrix {
        val m = computePhotoMetrics(photoWidth, photoHeight, canvasWidth, canvasHeight, photo)
        return Matrix().apply {
            setScale(m.effectiveScale, m.effectiveScale)
            postTranslate(m.translateX, m.translateY)
        }
    }

    /**
     * Hit-tests whether a canvas-space point (px, py) lies within the rotated bounding box of [layer].
     */
    fun hitTestLayer(
        px: Float,
        py: Float,
        layer: TextLayer,
        canvasWidth: Float,
        canvasHeight: Float,
        boxWidth: Float,
        boxHeight: Float
    ): Boolean {
        val cx = canvasWidth * (0.5f + layer.centerX)
        val cy = canvasHeight * (0.5f + layer.centerY)
        val dx = px - cx
        val dy = py - cy
        val rad = Math.toRadians(-layer.rotationDegrees.toDouble())
        val localX = (dx * cos(rad) - dy * sin(rad)).toFloat()
        val localY = (dx * sin(rad) + dy * cos(rad)).toFloat()
        val halfW = (boxWidth * layer.scale) / 2f
        val halfH = (boxHeight * layer.scale) / 2f
        return localX in -halfW..halfW && localY in -halfH..halfH
    }
}
