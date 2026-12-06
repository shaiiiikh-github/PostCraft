package com.postcraft.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FontCatalogTest {

    @Test
    fun `font catalog has 10 unique OFL entries including light default`() {
        assertEquals(10, FontCatalog.entries.size)
        val ids = FontCatalog.entries.map { it.id }
        assertEquals(ids.size, ids.distinct().size)
        assertTrue(FontCatalog.entries.all { it.licenseName.contains("Open Font License") })

        val light = FontCatalog.findById(FontCatalog.DEFAULT_FONT_ID)
        assertEquals("light", light.id)
        assertEquals("Josefin Sans Light", light.familyDisplayName)
        assertEquals(300, light.targetWeight)
    }

    @Test
    fun `unknown font id falls back safely to default light preset`() {
        val fallback = FontCatalog.findById("non_existent_font")
        assertEquals(FontCatalog.DEFAULT_FONT_ID, fallback.id)
    }
}
