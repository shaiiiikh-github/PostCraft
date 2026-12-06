package com.postcraft.app.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.graphics.ColorUtils as AndroidColorUtils
import androidx.core.graphics.withTranslation
import com.postcraft.app.domain.BackgroundSource
import com.postcraft.app.domain.EditorState
import com.postcraft.app.domain.OverlayConfig
import com.postcraft.app.domain.OverlayMode
import com.postcraft.app.domain.TextAlignOption
import com.postcraft.app.domain.TextEffect
import com.postcraft.app.domain.TextLayer
import com.postcraft.app.util.GeometryUtils
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

data class MeasuredLayerBounds(
    val widthPx: Float,
    val heightPx: Float
)

/**
 * Shared WYSIWYG renderer used by both the live Compose preview and the full-resolution
 * Bitmap exporter. Coordinates are scaled proportionally from a 1080px reference width.
 */
object PostCraftRenderer {

    private const val REFERENCE_WIDTH_PX = 1080f
    private const val SAFE_TEXT_WRAP_RATIO = 0.84f

    fun render(
        canvas: Canvas,
        widthPx: Int,
        heightPx: Int,
        state: EditorState,
        photoBitmap: Bitmap?,
        typefaceResolver: (String) -> Typeface = { Typeface.DEFAULT }
    ) {
        if (widthPx <= 0 || heightPx <= 0) return
        val w = widthPx.toFloat()
        val h = heightPx.toFloat()
        val scaleFactor = w / REFERENCE_WIDTH_PX

        drawBackground(canvas, w, h, state.background, photoBitmap)
        drawOverlay(canvas, w, h, state.overlay)
        state.textLayers.forEach { layer ->
            drawTextLayer(
                canvas = canvas,
                canvasWidth = w,
                canvasHeight = h,
                scaleFactor = scaleFactor,
                layer = layer,
                typeface = typefaceResolver(layer.fontId)
            )
        }
    }

    fun measureLayerBounds(
        canvasWidth: Float,
        layer: TextLayer,
        typeface: Typeface = Typeface.DEFAULT
    ): MeasuredLayerBounds {
        if (canvasWidth <= 0f) return MeasuredLayerBounds(0f, 0f)
        val scaleFactor = canvasWidth / REFERENCE_WIDTH_PX
        val paint = buildTextPaint(layer, scaleFactor, typeface)
        val layout = buildStaticLayout(layer, canvasWidth, paint)
        var maxLineW = 0f
        for (i in 0 until layout.lineCount) {
            maxLineW = max(maxLineW, layout.getLineWidth(i))
        }
        val measuredW = max(maxLineW, 48f * scaleFactor)
        val measuredH = max(layout.height.toFloat(), 32f * scaleFactor)
        return MeasuredLayerBounds(measuredW, measuredH)
    }

    private fun drawBackground(
        canvas: Canvas,
        width: Float,
        height: Float,
        background: BackgroundSource,
        photoBitmap: Bitmap?
    ) {
        when (background) {
            is BackgroundSource.SolidColor -> {
                canvas.drawColor(background.colorArgb)
            }

            is BackgroundSource.Gradient -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f,
                        0f,
                        0f,
                        height,
                        background.topColorArgb,
                        background.bottomColorArgb,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, width, height, paint)
            }

            is BackgroundSource.Photo -> {
                if (photoBitmap != null && !photoBitmap.isRecycled) {
                    val matrix = GeometryUtils.buildPhotoMatrix(
                        photoWidth = photoBitmap.width,
                        photoHeight = photoBitmap.height,
                        canvasWidth = width,
                        canvasHeight = height,
                        photo = background
                    )
                    val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                    canvas.drawBitmap(photoBitmap, matrix, bitmapPaint)
                } else {
                    canvas.drawColor(Color.rgb(22, 24, 30))
                }
            }
        }
    }

    private fun drawOverlay(
        canvas: Canvas,
        width: Float,
        height: Float,
        overlay: OverlayConfig
    ) {
        if (overlay.mode == OverlayMode.NONE || overlay.opacity <= 0.001f) return
        val baseColor = when (overlay.mode) {
            OverlayMode.BLACK -> Color.BLACK
            OverlayMode.WHITE -> Color.WHITE
            OverlayMode.COLOR -> overlay.colorArgb
            OverlayMode.NONE -> return
        }
        val alpha = (overlay.opacity.coerceIn(0f, 1f) * 255f).roundToInt()
        val overlayColor = Color.argb(
            alpha,
            Color.red(baseColor),
            Color.green(baseColor),
            Color.blue(baseColor)
        )

        if (!overlay.isGradientFade) {
            val paint = Paint().apply { color = overlayColor }
            canvas.drawRect(0f, 0f, width, height, paint)
        } else {
            val transparent = Color.argb(
                0,
                Color.red(baseColor),
                Color.green(baseColor),
                Color.blue(baseColor)
            )
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    0f,
                    height,
                    overlayColor,
                    transparent,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width, height, paint)
        }
    }

    private fun drawTextLayer(
        canvas: Canvas,
        canvasWidth: Float,
        canvasHeight: Float,
        scaleFactor: Float,
        layer: TextLayer,
        typeface: Typeface
    ) {
        if (layer.text.isBlank()) return
        val paint = buildTextPaint(layer, scaleFactor, typeface)
        val layout = buildStaticLayout(layer, canvasWidth, paint)

        val cx = canvasWidth * (0.5f + layer.centerX)
        val cy = canvasHeight * (0.5f + layer.centerY)

        canvas.withTranslation(cx, cy) {
            rotate(layer.rotationDegrees)
            scale(layer.scale, layer.scale)
            translate(-layout.width / 2f, -layout.height / 2f)

            val effectiveAlpha = (layer.opacity.coerceIn(0f, 1f) * 255f).roundToInt()

            when (layer.effect) {
                TextEffect.NONE -> {
                    layout.draw(this)
                }

                TextEffect.SHADOW -> {
                    paint.setShadowLayer(
                        14f * scaleFactor,
                        0f,
                        6f * scaleFactor,
                        Color.argb((effectiveAlpha * 0.78f).roundToInt(), 0, 0, 0)
                    )
                    layout.draw(this)
                    paint.clearShadowLayer()
                }

                TextEffect.OUTLINE -> {
                    val strokePaint = TextPaint(paint).apply {
                        style = Paint.Style.STROKE
                        strokeJoin = Paint.Join.ROUND
                        strokeCap = Paint.Cap.ROUND
                        strokeWidth = max(3f * scaleFactor, layer.fontSizeRefPx * 0.11f * scaleFactor)
                        val luminance = AndroidColorUtils.calculateLuminance(layer.colorArgb)
                        color = if (luminance > 0.35) {
                            Color.argb(effectiveAlpha, 12, 12, 16)
                        } else {
                            Color.argb(effectiveAlpha, 255, 255, 255)
                        }
                    }
                    val strokeLayout = buildStaticLayout(layer, canvasWidth, strokePaint)
                    strokeLayout.draw(this)
                    layout.draw(this)
                }

                TextEffect.HIGHLIGHT_PILL -> {
                    drawHighlightPills(this, layout, layer, scaleFactor, effectiveAlpha)
                    layout.draw(this)
                }

                TextEffect.NEON_GLOW -> {
                    val glowColor = applyAlpha(layer.colorArgb, (effectiveAlpha * 0.85f).roundToInt())
                    paint.setShadowLayer(26f * scaleFactor, 0f, 0f, glowColor)
                    layout.draw(this)
                    // Second crisp core pass for luminous neon tube feel
                    paint.setShadowLayer(10f * scaleFactor, 0f, 0f, glowColor)
                    layout.draw(this)
                    paint.clearShadowLayer()
                    paint.color = applyAlpha(
                        AndroidColorUtils.blendARGB(layer.colorArgb, Color.WHITE, 0.45f),
                        effectiveAlpha
                    )
                    layout.draw(this)
                }
            }
        }
    }

    private fun drawHighlightPills(
        canvas: Canvas,
        layout: StaticLayout,
        layer: TextLayer,
        scaleFactor: Float,
        effectiveAlpha: Int
    ) {
        val luminance = AndroidColorUtils.calculateLuminance(layer.colorArgb)
        val pillBase = if (luminance > 0.45) Color.rgb(18, 18, 22) else Color.WHITE
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(
                (effectiveAlpha * 0.90f).roundToInt(),
                Color.red(pillBase),
                Color.green(pillBase),
                Color.blue(pillBase)
            )
        }
        val padH = 18f * scaleFactor
        val padV = 6f * scaleFactor
        val corner = 14f * scaleFactor

        for (i in 0 until layout.lineCount) {
            val lineStart = layout.getLineStart(i)
            val lineEnd = layout.getLineVisibleEnd(i)
            if (lineEnd <= lineStart) continue
            val left = layout.getLineLeft(i) - padH
            val right = layout.getLineRight(i) + padH
            val top = layout.getLineTop(i).toFloat() - padV
            val bottom = layout.getLineBottom(i).toFloat() + padV
            canvas.drawRoundRect(RectF(left, top, right, bottom), corner, corner, pillPaint)
        }
    }

    private fun buildTextPaint(
        layer: TextLayer,
        scaleFactor: Float,
        typeface: Typeface
    ): TextPaint {
        val alpha = (layer.opacity.coerceIn(0f, 1f) * 255f).roundToInt()
        return TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            this.typeface = typeface
            textSize = layer.fontSizeRefPx * scaleFactor
            letterSpacing = layer.letterSpacingEm
            color = applyAlpha(layer.colorArgb, alpha)
        }
    }

    private fun buildStaticLayout(
        layer: TextLayer,
        canvasWidth: Float,
        paint: TextPaint
    ): StaticLayout {
        val displayText = if (layer.uppercase) {
            layer.text.uppercase(Locale.getDefault())
        } else {
            layer.text
        }
        val wrapWidthPx = (canvasWidth * SAFE_TEXT_WRAP_RATIO).roundToInt().coerceAtLeast(1)
        val alignment = when (layer.alignment) {
            TextAlignOption.LEFT -> Layout.Alignment.ALIGN_NORMAL
            TextAlignOption.CENTER -> Layout.Alignment.ALIGN_CENTER
            TextAlignOption.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
        }
        return StaticLayout.Builder.obtain(displayText, 0, displayText.length, paint, wrapWidthPx)
            .setAlignment(alignment)
            .setLineSpacing(0f, layer.lineHeightMultiplier.coerceIn(0.8f, 2.5f))
            .setIncludePad(false)
            .build()
    }

    private fun applyAlpha(colorArgb: Int, alpha: Int): Int =
        Color.argb(
            alpha.coerceIn(0, 255),
            Color.red(colorArgb),
            Color.green(colorArgb),
            Color.blue(colorArgb)
        )
}
