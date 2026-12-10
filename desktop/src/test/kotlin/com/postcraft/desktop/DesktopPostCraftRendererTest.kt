package com.postcraft.desktop

import com.postcraft.app.domain.AspectRatioPreset
import com.postcraft.app.domain.SamplePresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.imageio.ImageIO

class DesktopPostCraftRendererTest {

    @Test
    fun `exports full resolution 9_16 jpeg and 1_1 png with bundled fonts`() {
        val fontCache = DesktopFontCache()
        val demo = SamplePresets.demoState()
        val tempDir = createTempDir("postcraft_desktop_test")
        try {
            val jpgFile = File(tempDir, "story.jpg")
            val okJpg = DesktopMediaHelper.exportFullResolution(
                state = demo,
                photoImage = null,
                fontCache = fontCache,
                format = DesktopExportFormat.JPEG,
                jpegQuality = 90,
                outputFile = jpgFile
            )
            assertTrue(okJpg)
            assertTrue(jpgFile.length() > 10_000L)
            val decodedJpg = ImageIO.read(jpgFile)
            assertEquals(1080, decodedJpg.width)
            assertEquals(1920, decodedJpg.height)

            val pngFile = File(tempDir, "square.png")
            val squareState = demo.copy(aspectRatio = AspectRatioPreset.SQUARE_1_1)
            val okPng = DesktopMediaHelper.exportFullResolution(
                state = squareState,
                photoImage = null,
                fontCache = fontCache,
                format = DesktopExportFormat.PNG,
                jpegQuality = 100,
                outputFile = pngFile
            )
            assertTrue(okPng)
            assertTrue(pngFile.length() > 10_000L)
            val decodedPng = ImageIO.read(pngFile)
            assertEquals(1080, decodedPng.width)
            assertEquals(1080, decodedPng.height)
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
