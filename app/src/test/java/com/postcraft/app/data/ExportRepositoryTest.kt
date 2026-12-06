package com.postcraft.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportRepositoryTest {

    @Test
    fun `export file name uses expected prefix and extension`() {
        val jpg = ExportRepository.buildExportFileName(ExportFormat.JPEG, timestampMs = 1_700_000_000_000L)
        val png = ExportRepository.buildExportFileName(ExportFormat.PNG, timestampMs = 1_700_000_000_000L)
        assertTrue(jpg.startsWith("PostCraft_"))
        assertTrue(jpg.endsWith(".jpg"))
        assertTrue(png.endsWith(".png"))
        assertEquals("image/jpeg", ExportFormat.JPEG.mimeType)
        assertEquals("image/png", ExportFormat.PNG.mimeType)
    }
}
