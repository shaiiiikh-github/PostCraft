package com.postcraft.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FontCatalogTest {

    @Test
    fun `font catalog has 19 unique OFL entries including light default, dot, marker, and brush fonts`() {
        assertEquals(19, FontCatalog.entries.size)
        val ids = FontCatalog.entries.map { it.id }
        assertEquals(ids.size, ids.distinct().size)
        assertTrue(FontCatalog.entries.all { it.licenseName.contains("Open Font License") })
        assertEquals("Doto Bold", FontCatalog.findById("dot").familyDisplayName)
        assertEquals("DotGothic16", FontCatalog.findById("pixel_dot").familyDisplayName)
        assertEquals("Gochi Hand", FontCatalog.findById("marker").familyDisplayName)
        assertEquals("Gloria Hallelujah", FontCatalog.findById("indie").familyDisplayName)
        assertEquals("Indie Flower", FontCatalog.findById("casual").familyDisplayName)
        assertEquals("Give You Glory", FontCatalog.findById("sketch").familyDisplayName)
        assertEquals("Amatic SC Bold", FontCatalog.findById("tall_hand").familyDisplayName)
        assertEquals("East Sea Dokdo", FontCatalog.findById("dry_brush").familyDisplayName)
        assertEquals("Sedgwick Ave Display", FontCatalog.findById("street_brush").familyDisplayName)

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
