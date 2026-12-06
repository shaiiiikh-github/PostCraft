package com.postcraft.app.ui.editor

import com.postcraft.app.domain.AspectRatioPreset
import com.postcraft.app.domain.BackgroundSource
import com.postcraft.app.domain.EditorState
import com.postcraft.app.domain.OverlayConfig
import com.postcraft.app.domain.OverlayMode
import com.postcraft.app.domain.TextAlignOption
import com.postcraft.app.domain.TextEffect
import com.postcraft.app.domain.TextLayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class EditorStateSerializerTest {

    @Test
    fun `json roundtrip preserves aspect ratio, photo, overlay, and layers`() {
        val original = EditorState(
            aspectRatio = AspectRatioPreset.PORTRAIT_4_5,
            background = BackgroundSource.Photo(
                uriString = "content://media/external/images/media/42",
                scale = 1.85f,
                panX = -0.25f,
                panY = 0.4f
            ),
            overlay = OverlayConfig(
                mode = OverlayMode.COLOR,
                opacity = 0.42f,
                isGradientFade = true,
                colorArgb = 0xFF3C1642.toInt()
            ),
            textLayers = listOf(
                TextLayer(
                    id = "l1",
                    text = "\"HELLO\nWORLD\"",
                    centerX = 0.1f,
                    centerY = -0.2f,
                    scale = 1.3f,
                    rotationDegrees = -12f,
                    fontId = "neon",
                    colorArgb = 0xFF8ECAE6.toInt(),
                    fontSizeRefPx = 64f,
                    alignment = TextAlignOption.LEFT,
                    uppercase = false,
                    letterSpacingEm = 0.08f,
                    lineHeightMultiplier = 1.45f,
                    opacity = 0.9f,
                    effect = TextEffect.NEON_GLOW
                )
            ),
            selectedLayerId = "l1",
            showSafeZones = false,
            recentColors = listOf(0xFF8ECAE6.toInt(), 0xFFFFFFFF.toInt())
        )

        val json = EditorStateSerializer.toJson(original)
        val restored = EditorStateSerializer.fromJson(json)
        assertNotNull(restored)
        assertEquals(original, restored)
    }
}
