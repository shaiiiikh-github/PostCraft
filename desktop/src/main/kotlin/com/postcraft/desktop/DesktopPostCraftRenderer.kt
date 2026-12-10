package com.postcraft.desktop

import com.postcraft.app.domain.BackgroundSource
import com.postcraft.app.domain.EditorState
import com.postcraft.app.domain.OverlayConfig
import com.postcraft.app.domain.OverlayMode
import com.postcraft.app.domain.TextAlignOption
import com.postcraft.app.domain.TextEffect
import com.postcraft.app.domain.TextLayer
import com.postcraft.app.util.PhotoCropMath
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.Color
import org.jetbrains.skia.FilterBlurMode
import org.jetbrains.skia.Image
import org.jetbrains.skia.MaskFilter
import org.jetbrains.skia.Paint
import org.jetbrains.skia.PaintMode
import org.jetbrains.skia.PaintStrokeCap
import org.jetbrains.skia.PaintStrokeJoin
import org.jetbrains.skia.RRect
import org.jetbrains.skia.Rect
import org.jetbrains.skia.SamplingMode
import org.jetbrains.skia.Shader
import org.jetbrains.skia.paragraph.Alignment
import org.jetbrains.skia.paragraph.Paragraph
import org.jetbrains.skia.paragraph.ParagraphBuilder
import org.jetbrains.skia.paragraph.ParagraphStyle
import org.jetbrains.skia.paragraph.Shadow
import org.jetbrains.skia.paragraph.TextStyle
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

data class DesktopMeasuredBounds(
    val widthPx: Float,
    val heightPx: Float
)

/**
 * Shared Skia WYSIWYG renderer used for both the live Windows Compose Desktop preview
 * and offscreen full-resolution PNG/JPEG export.
 */
object DesktopPostCraftRenderer {

    private const val REFERENCE_WIDTH_PX = 1080f
    private const val SAFE_TEXT_WRAP_RATIO = 0.84f

    fun render(
        canvas: Canvas,
        widthPx: Int,
        heightPx: Int,
        state: EditorState,
        photoImage: Image?,
        fontCache: DesktopFontCache
    ) {
        if (widthPx <= 0 || heightPx <= 0) return
        val w = widthPx.toFloat()
        val h = heightPx.toFloat()
        val scaleFactor = w / REFERENCE_WIDTH_PX

        canvas.save()
        canvas.clipRect(Rect.makeWH(w, h))
        drawBackground(canvas, w, h, state.background, photoImage)
        drawOverlay(canvas, w, h, state.overlay)
        state.textLayers.forEach { layer ->
            drawTextLayer(
                canvas = canvas,
                canvasWidth = w,
                canvasHeight = h,
                scaleFactor = scaleFactor,
                layer = layer,
                fontCache = fontCache
            )
        }
        canvas.restore()
    }

    fun measureLayerBounds(
        canvasWidth: Float,
        layer: TextLayer,
        fontCache: DesktopFontCache
    ): DesktopMeasuredBounds {
        if (canvasWidth <= 0f) return DesktopMeasuredBounds(0f, 0f)
        val scaleFactor = canvasWidth / REFERENCE_WIDTH_PX
        val paragraph = buildParagraph(layer, canvasWidth, scaleFactor, fontCache, buildPaintForPass(layer, scaleFactor, PassMode.FILL))
        val w = max(paragraph.maxIntrinsicWidth.coerceAtMost(canvasWidth * SAFE_TEXT_WRAP_RATIO), 48f * scaleFactor)
        val h = max(paragraph.height, 32f * scaleFactor)
        return DesktopMeasuredBounds(w, h)
    }

    private fun drawBackground(
        canvas: Canvas,
        width: Float,
        height: Float,
        background: BackgroundSource,
        photoImage: Image?
    ) {
        when (background) {
            is BackgroundSource.SolidColor -> {
                canvas.drawRect(Rect.makeWH(width, height), Paint().apply { color = background.colorArgb })
            }

            is BackgroundSource.Gradient -> {
                val paint = Paint().apply {
                    isAntiAlias = true
                    shader = Shader.makeLinearGradient(
                        0f,
                        0f,
                        0f,
                        height,
                        intArrayOf(background.topColorArgb, background.bottomColorArgb)
                    )
                }
                canvas.drawRect(Rect.makeWH(width, height), paint)
            }

            is BackgroundSource.Photo -> {
                if (photoImage != null) {
                    val m = PhotoCropMath.computePhotoMetrics(
                        photoWidth = photoImage.width,
                        photoHeight = photoImage.height,
                        canvasWidth = width,
                        canvasHeight = height,
                        photo = background
                    )
                    val dst = Rect.makeXYWH(m.translateX, m.translateY, m.scaledWidth, m.scaledHeight)
                    val src = Rect.makeWH(photoImage.width.toFloat(), photoImage.height.toFloat())
                    canvas.drawImageRect(
                        image = photoImage,
                        src = src,
                        dst = dst,
                        samplingMode = SamplingMode.MITCHELL,
                        paint = Paint().apply { isAntiAlias = true },
                        strict = true
                    )
                } else {
                    canvas.drawRect(Rect.makeWH(width, height), Paint().apply {
                        color = Color.makeRGB(22, 24, 30)
                    })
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
        val overlayColor = Color.withA(baseColor, alpha)

        if (!overlay.isGradientFade) {
            canvas.drawRect(Rect.makeWH(width, height), Paint().apply { color = overlayColor })
        } else {
            val transparent = Color.withA(baseColor, 0)
            val paint = Paint().apply {
                isAntiAlias = true
                shader = Shader.makeLinearGradient(
                    0f,
                    0f,
                    0f,
                    height,
                    intArrayOf(overlayColor, transparent)
                )
            }
            canvas.drawRect(Rect.makeWH(width, height), paint)
        }
    }

    private enum class PassMode { FILL, STROKE, GLOW_CORE }

    private fun drawTextLayer(
        canvas: Canvas,
        canvasWidth: Float,
        canvasHeight: Float,
        scaleFactor: Float,
        layer: TextLayer,
        fontCache: DesktopFontCache
    ) {
        if (layer.text.isBlank()) return
        val cx = canvasWidth * (0.5f + layer.centerX)
        val cy = canvasHeight * (0.5f + layer.centerY)

        val mainParagraph = buildParagraph(
            layer = layer,
            canvasWidth = canvasWidth,
            scaleFactor = scaleFactor,
            fontCache = fontCache,
            foreground = buildPaintForPass(layer, scaleFactor, PassMode.FILL),
            shadow = if (layer.effect == TextEffect.SHADOW) {
                Shadow(
                    color = Color.withA(Color.BLACK, (layer.opacity * 200f).roundToInt()),
                    offsetX = 0f,
                    offsetY = 6f * scaleFactor,
                    blurSigma = (7f * scaleFactor).toDouble()
                )
            } else null
        )

        val layoutW = mainParagraph.maxWidth
        val layoutH = mainParagraph.height

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(layer.rotationDegrees)
        canvas.scale(layer.scale, layer.scale)
        canvas.translate(-layoutW / 2f, -layoutH / 2f)

        when (layer.effect) {
            TextEffect.NONE, TextEffect.SHADOW -> {
                mainParagraph.paint(canvas, 0f, 0f)
            }

            TextEffect.OUTLINE -> {
                val strokeParagraph = buildParagraph(
                    layer = layer,
                    canvasWidth = canvasWidth,
                    scaleFactor = scaleFactor,
                    fontCache = fontCache,
                    foreground = buildPaintForPass(layer, scaleFactor, PassMode.STROKE)
                )
                strokeParagraph.paint(canvas, 0f, 0f)
                mainParagraph.paint(canvas, 0f, 0f)
            }

            TextEffect.HIGHLIGHT_PILL -> {
                drawHighlightPills(canvas, mainParagraph, layer, scaleFactor)
                mainParagraph.paint(canvas, 0f, 0f)
            }

            TextEffect.NEON_GLOW -> {
                val alpha = (layer.opacity.coerceIn(0f, 1f) * 255f).roundToInt()
                val glowColor = Color.withA(layer.colorArgb, (alpha * 0.85f).roundToInt())
                val outerGlow = buildParagraph(
                    layer = layer,
                    canvasWidth = canvasWidth,
                    scaleFactor = scaleFactor,
                    fontCache = fontCache,
                    foreground = Paint().apply {
                        isAntiAlias = true
                        color = glowColor
                        maskFilter = MaskFilter.makeBlur(FilterBlurMode.NORMAL, 13f * scaleFactor)
                    }
                )
                val innerGlow = buildParagraph(
                    layer = layer,
                    canvasWidth = canvasWidth,
                    scaleFactor = scaleFactor,
                    fontCache = fontCache,
                    foreground = Paint().apply {
                        isAntiAlias = true
                        color = glowColor
                        maskFilter = MaskFilter.makeBlur(FilterBlurMode.NORMAL, 5f * scaleFactor)
                    }
                )
                val core = buildParagraph(
                    layer = layer,
                    canvasWidth = canvasWidth,
                    scaleFactor = scaleFactor,
                    fontCache = fontCache,
                    foreground = buildPaintForPass(layer, scaleFactor, PassMode.GLOW_CORE)
                )
                outerGlow.paint(canvas, 0f, 0f)
                innerGlow.paint(canvas, 0f, 0f)
                core.paint(canvas, 0f, 0f)
            }
        }

        canvas.restore()
    }

    private fun drawHighlightPills(
        canvas: Canvas,
        paragraph: Paragraph,
        layer: TextLayer,
        scaleFactor: Float
    ) {
        val alpha = (layer.opacity.coerceIn(0f, 1f) * 255f).roundToInt()
        val lum = relativeLuminance(layer.colorArgb)
        val pillBase = if (lum > 0.45) Color.makeRGB(18, 18, 22) else Color.WHITE
        val pillPaint = Paint().apply {
            isAntiAlias = true
            color = Color.withA(pillBase, (alpha * 0.90f).roundToInt())
        }
        val padH = 18f * scaleFactor
        val padV = 6f * scaleFactor
        val corner = 14f * scaleFactor

        paragraph.lineMetrics.forEach { lm ->
            if (lm.width <= 0.5) return@forEach
            val left = lm.left.toFloat() - padH
            val right = (lm.left + lm.width).toFloat() + padH
            val top = (lm.baseline - lm.ascent).toFloat() - padV
            val bottom = (lm.baseline + lm.descent).toFloat() + padV
            canvas.drawRRect(RRect.makeLTRB(left, top, right, bottom, corner), pillPaint)
        }
    }

    private fun buildPaintForPass(
        layer: TextLayer,
        scaleFactor: Float,
        mode: PassMode
    ): Paint {
        val alpha = (layer.opacity.coerceIn(0f, 1f) * 255f).roundToInt()
        return when (mode) {
            PassMode.FILL -> Paint().apply {
                isAntiAlias = true
                color = Color.withA(layer.colorArgb, alpha)
            }
            PassMode.STROKE -> Paint().apply {
                isAntiAlias = true
                this.mode = PaintMode.STROKE
                strokeJoin = PaintStrokeJoin.ROUND
                strokeCap = PaintStrokeCap.ROUND
                strokeWidth = max(3f * scaleFactor, layer.fontSizeRefPx * 0.11f * scaleFactor)
                val lum = relativeLuminance(layer.colorArgb)
                val outlineBase = if (lum > 0.35) Color.makeRGB(12, 12, 16) else Color.WHITE
                color = Color.withA(outlineBase, alpha)
            }
            PassMode.GLOW_CORE -> {
                val blended = blendWithWhite(layer.colorArgb, 0.45f)
                Paint().apply {
                    isAntiAlias = true
                    color = Color.withA(blended, alpha)
                }
            }
        }
    }

    private fun buildParagraph(
        layer: TextLayer,
        canvasWidth: Float,
        scaleFactor: Float,
        fontCache: DesktopFontCache,
        foreground: Paint,
        shadow: Shadow? = null
    ): Paragraph {
        val displayText = if (layer.uppercase) {
            layer.text.uppercase(Locale.getDefault())
        } else {
            layer.text
        }
        val wrapWidth = (canvasWidth * SAFE_TEXT_WRAP_RATIO).coerceAtLeast(1f)
        val fontSizePx = layer.fontSizeRefPx * scaleFactor

        val paraAlign = when (layer.alignment) {
            TextAlignOption.LEFT -> Alignment.LEFT
            TextAlignOption.CENTER -> Alignment.CENTER
            TextAlignOption.RIGHT -> Alignment.RIGHT
        }

        val paragraphStyle = ParagraphStyle().apply {
            alignment = paraAlign
        }
        val textStyle = TextStyle().apply {
            fontFamilies = arrayOf(layer.fontId)
            fontSize = fontSizePx
            letterSpacing = layer.letterSpacingEm * fontSizePx
            height = layer.lineHeightMultiplier.coerceIn(0.8f, 2.5f)
            this.foreground = foreground
            if (shadow != null) {
                addShadow(shadow)
            }
        }

        return ParagraphBuilder(paragraphStyle, fontCache.fontCollection).use { builder ->
            builder.pushStyle(textStyle)
            builder.addText(displayText)
            builder.popStyle()
            builder.build().apply {
                layout(wrapWidth)
            }
        }
    }

    private fun relativeLuminance(argb: Int): Double {
        val r = ((argb ushr 16) and 0xFF) / 255.0
        val g = ((argb ushr 8) and 0xFF) / 255.0
        val b = (argb and 0xFF) / 255.0
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun blendWithWhite(argb: Int, ratio: Float): Int {
        val inv = 1f - ratio
        val r = (((argb ushr 16) and 0xFF) * inv + 255f * ratio).roundToInt().coerceIn(0, 255)
        val g = (((argb ushr 8) and 0xFF) * inv + 255f * ratio).roundToInt().coerceIn(0, 255)
        val b = ((argb and 0xFF) * inv + 255f * ratio).roundToInt().coerceIn(0, 255)
        return Color.makeRGB(r, g, b)
    }
}
