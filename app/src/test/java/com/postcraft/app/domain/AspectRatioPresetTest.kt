package com.postcraft.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AspectRatioPresetTest {

    @Test
    fun `export dimensions match Instagram presets`() {
        assertEquals(1080 to 1920, AspectRatioPreset.STORY_9_16.let { it.exportWidth to it.exportHeight })
        assertEquals(1080 to 1350, AspectRatioPreset.PORTRAIT_4_5.let { it.exportWidth to it.exportHeight })
        assertEquals(1080 to 1080, AspectRatioPreset.SQUARE_1_1.let { it.exportWidth to it.exportHeight })
        assertEquals(1080 to 1440, AspectRatioPreset.GRID_3_4.let { it.exportWidth to it.exportHeight })
        assertEquals(1080 to 566, AspectRatioPreset.LANDSCAPE_1_91_1.let { it.exportWidth to it.exportHeight })
    }

    @Test
    fun `safe zones are only enabled for 9_16 story preset`() {
        assertTrue(AspectRatioPreset.STORY_9_16.supportsSafeZones)
        assertFalse(AspectRatioPreset.PORTRAIT_4_5.supportsSafeZones)
        assertFalse(AspectRatioPreset.SQUARE_1_1.supportsSafeZones)
        assertFalse(AspectRatioPreset.GRID_3_4.supportsSafeZones)
        assertFalse(AspectRatioPreset.LANDSCAPE_1_91_1.supportsSafeZones)
    }

    @Test
    fun `refitTextLayers preserves layer count and clamps coordinates inside visible bounds`() {
        val layer = TextLayer(
            id = "t1",
            text = "HELLO",
            centerX = 0.49f,
            centerY = -0.49f,
            scale = 1.0f
        )
        val refitted = RatioRefitMath.refitTextLayers(
            layers = listOf(layer),
            oldRatio = AspectRatioPreset.STORY_9_16,
            newRatio = AspectRatioPreset.LANDSCAPE_1_91_1
        )
        assertEquals(1, refitted.size)
        assertEquals(0.42f, refitted[0].centerX, 0.0001f)
        assertEquals(-0.42f, refitted[0].centerY, 0.0001f)
        assertTrue(refitted[0].scale < 1.0f)
    }

    @Test
    fun `refitPhoto clamps scale and pan within normalized bounds`() {
        val photo = BackgroundSource.Photo(
            uriString = "content://test/1",
            scale = 0.5f,
            panX = 2.5f,
            panY = -3.0f
        )
        val refitted = RatioRefitMath.refitPhoto(photo)
        assertEquals(1.0f, refitted.scale, 0.0001f)
        assertEquals(1.0f, refitted.panX, 0.0001f)
        assertEquals(-1.0f, refitted.panY, 0.0001f)
    }
}
