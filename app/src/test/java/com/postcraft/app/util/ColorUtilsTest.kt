package com.postcraft.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ColorUtilsTest {

    @Test
    fun `argb to hsv and back preserves color channels`() {
        val samples = listOf(
            0xFFFFFFFF.toInt(),
            0xFF000000.toInt(),
            0xFFFF0000.toInt(),
            0xFF00FF00.toInt(),
            0xFF0000FF.toInt(),
            0xFFE8A87C.toInt()
        )
        samples.forEach { original ->
            val hsv = ColorUtils.argbToHsv(original)
            val roundtrip = ColorUtils.hsvToArgb(hsv[0], hsv[1], hsv[2])
            assertEquals(original, roundtrip)
        }
    }

    @Test
    fun `hex formatting and parsing work for 3 and 6 digit hex`() {
        assertEquals("#E8A87C", ColorUtils.formatHex(0xFFE8A87C.toInt()))
        assertEquals(0xFFE8A87C.toInt(), ColorUtils.parseHexOrNull("#E8A87C"))
        assertEquals(0xFFE8A87C.toInt(), ColorUtils.parseHexOrNull("e8a87c"))
        assertEquals(0xFFFF00AA.toInt(), ColorUtils.parseHexOrNull("#F0A"))
        assertNull(ColorUtils.parseHexOrNull("not_hex"))
        assertNull(ColorUtils.parseHexOrNull("#12"))
    }
}
