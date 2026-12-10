package com.postcraft.app.util

import android.graphics.Matrix
import com.postcraft.app.domain.BackgroundSource
import com.postcraft.app.domain.TextLayer

object GeometryUtils {

    fun computePhotoMetrics(
        photoWidth: Int,
        photoHeight: Int,
        canvasWidth: Float,
        canvasHeight: Float,
        photo: BackgroundSource.Photo
    ): PhotoLayoutMetrics = PhotoCropMath.computePhotoMetrics(
        photoWidth = photoWidth,
        photoHeight = photoHeight,
        canvasWidth = canvasWidth,
        canvasHeight = canvasHeight,
        photo = photo
    )

    fun buildPhotoMatrix(
        photoWidth: Int,
        photoHeight: Int,
        canvasWidth: Float,
        canvasHeight: Float,
        photo: BackgroundSource.Photo
    ): Matrix {
        val m = PhotoCropMath.computePhotoMetrics(photoWidth, photoHeight, canvasWidth, canvasHeight, photo)
        return Matrix().apply {
            setScale(m.effectiveScale, m.effectiveScale)
            postTranslate(m.translateX, m.translateY)
        }
    }

    fun hitTestLayer(
        px: Float,
        py: Float,
        layer: TextLayer,
        canvasWidth: Float,
        canvasHeight: Float,
        boxWidth: Float,
        boxHeight: Float
    ): Boolean = PhotoCropMath.hitTestLayer(
        px = px,
        py = py,
        layer = layer,
        canvasWidth = canvasWidth,
        canvasHeight = canvasHeight,
        boxWidth = boxWidth,
        boxHeight = boxHeight
    )
}
