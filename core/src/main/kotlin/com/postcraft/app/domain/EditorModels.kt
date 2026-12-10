package com.postcraft.app.domain

import kotlin.math.max
import kotlin.math.min

enum class AspectRatioPreset(
    val shortLabel: String,
    val displayTitle: String,
    val exportWidth: Int,
    val exportHeight: Int,
    val supportsSafeZones: Boolean = false
) {
    STORY_9_16("9:16", "Story / Reel", 1080, 1920, supportsSafeZones = true),
    PORTRAIT_4_5("4:5", "Feed Portrait", 1080, 1350),
    SQUARE_1_1("1:1", "Square", 1080, 1080),
    GRID_3_4("3:4", "Feed Grid", 1080, 1440),
    LANDSCAPE_1_91_1("1.91:1", "Landscape", 1080, 566);

    val aspectFloat: Float
        get() = exportWidth.toFloat() / exportHeight.toFloat()

    companion object {
        fun fromName(name: String?): AspectRatioPreset =
            entries.firstOrNull { it.name == name } ?: STORY_9_16
    }
}

enum class OverlayMode {
    NONE,
    BLACK,
    WHITE,
    COLOR;

    companion object {
        fun fromName(name: String?): OverlayMode =
            entries.firstOrNull { it.name == name } ?: BLACK
    }
}

data class OverlayConfig(
    val mode: OverlayMode = OverlayMode.BLACK,
    val opacity: Float = 0.75f,
    val isGradientFade: Boolean = false,
    val colorArgb: Int = 0xFF14213D.toInt()
)

enum class TextAlignOption {
    LEFT,
    CENTER,
    RIGHT;

    companion object {
        fun fromName(name: String?): TextAlignOption =
            entries.firstOrNull { it.name == name } ?: CENTER
    }
}

enum class TextEffect {
    NONE,
    SHADOW,
    OUTLINE,
    HIGHLIGHT_PILL,
    NEON_GLOW;

    companion object {
        fun fromName(name: String?): TextEffect =
            entries.firstOrNull { it.name == name } ?: NONE
    }
}

data class TextLayer(
    val id: String,
    val text: String,
    /** Normalized center X relative to canvas width (-0.5..0.5, 0 = horizontal center). */
    val centerX: Float = 0f,
    /** Normalized center Y relative to canvas height (-0.5..0.5, 0 = vertical center). */
    val centerY: Float = 0f,
    val scale: Float = 1f,
    val rotationDegrees: Float = 0f,
    val fontId: String = "light",
    val colorArgb: Int = 0xFFFFFFFF.toInt(),
    /** Font size at 1080px reference canvas width. */
    val fontSizeRefPx: Float = 54f,
    val alignment: TextAlignOption = TextAlignOption.CENTER,
    val uppercase: Boolean = true,
    /** Letter spacing in em units (Paint.letterSpacing). */
    val letterSpacingEm: Float = 0.14f,
    val lineHeightMultiplier: Float = 1.3f,
    val opacity: Float = 1f,
    val effect: TextEffect = TextEffect.NONE
)

sealed interface BackgroundSource {
    data class Photo(
        val uriString: String,
        val scale: Float = 1f,
        val panX: Float = 0f,
        val panY: Float = 0f
    ) : BackgroundSource

    data class SolidColor(
        val colorArgb: Int
    ) : BackgroundSource

    data class Gradient(
        val topColorArgb: Int,
        val bottomColorArgb: Int
    ) : BackgroundSource
}

data class EditorState(
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.STORY_9_16,
    val background: BackgroundSource = SamplePresets.defaultGradient,
    val overlay: OverlayConfig = OverlayConfig(),
    val textLayers: List<TextLayer> = emptyList(),
    val selectedLayerId: String? = null,
    val showSafeZones: Boolean = false,
    val recentColors: List<Int> = SamplePresets.initialRecentColors,
    val isEyedropperActive: Boolean = false
) {
    val selectedLayer: TextLayer?
        get() = textLayers.firstOrNull { it.id == selectedLayerId }
}

object RatioRefitMath {
    /**
     * Re-fits text layers when changing canvas aspect ratio so layers remain inside visible
     * bounds and retain proportional visual placement without changing their content.
     */
    fun refitTextLayers(
        layers: List<TextLayer>,
        oldRatio: AspectRatioPreset,
        newRatio: AspectRatioPreset
    ): List<TextLayer> {
        if (oldRatio == newRatio) return layers
        val heightScaleFactor = newRatio.exportHeight.toFloat() / oldRatio.exportHeight.toFloat()
        // Adjust scale gently when switching between extreme portrait and landscape
        val scaleFactor = if (heightScaleFactor < 0.7f) 0.85f else if (heightScaleFactor > 1.4f) 1.12f else 1f
        return layers.map { layer ->
            layer.copy(
                centerX = layer.centerX.coerceIn(-0.42f, 0.42f),
                centerY = layer.centerY.coerceIn(-0.42f, 0.42f),
                scale = (layer.scale * scaleFactor).coerceIn(0.4f, 3.5f)
            )
        }
    }

    /**
     * Re-fits photo zoom/pan when ratio changes, keeping zoom >= 1f and clamping pan within [-1, 1]
     * normalized slack so no blank canvas borders appear.
     */
    fun refitPhoto(photo: BackgroundSource.Photo): BackgroundSource.Photo =
        photo.copy(
            scale = max(1f, min(photo.scale, 6f)),
            panX = photo.panX.coerceIn(-1f, 1f),
            panY = photo.panY.coerceIn(-1f, 1f)
        )
}
