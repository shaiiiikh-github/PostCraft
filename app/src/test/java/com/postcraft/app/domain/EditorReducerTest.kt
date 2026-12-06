package com.postcraft.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorReducerTest {

    @Test
    fun `add duplicate bringToFront and delete layers work with undo and redo`() {
        var history = EditorHistoryState()

        history = EditorReducer.reduce(history, EditorAction.AddTextLayer("FIRST"))
        assertEquals(1, history.current.textLayers.size)
        val firstId = history.current.selectedLayerId!!

        history = EditorReducer.reduce(history, EditorAction.AddTextLayer("SECOND"))
        assertEquals(2, history.current.textLayers.size)
        val secondId = history.current.selectedLayerId!!

        history = EditorReducer.reduce(history, EditorAction.DuplicateTextLayer(firstId))
        assertEquals(3, history.current.textLayers.size)
        val duplicateId = history.current.selectedLayerId!!
        assertEquals("FIRST", history.current.selectedLayer?.text)

        history = EditorReducer.reduce(history, EditorAction.BringLayerToFront(firstId))
        assertEquals(firstId, history.current.textLayers.last().id)

        history = EditorReducer.reduce(history, EditorAction.DeleteTextLayer(duplicateId))
        assertEquals(2, history.current.textLayers.size)

        // Undo delete -> back to 3 layers
        history = EditorReducer.reduce(history, EditorAction.Undo)
        assertEquals(3, history.current.textLayers.size)

        // Redo delete -> back to 2 layers
        history = EditorReducer.reduce(history, EditorAction.Redo)
        assertEquals(2, history.current.textLayers.size)

        // Delete remaining layers
        history = EditorReducer.reduce(history, EditorAction.DeleteTextLayer(firstId))
        history = EditorReducer.reduce(history, EditorAction.DeleteTextLayer(secondId))
        assertTrue(history.current.textLayers.isEmpty())
        assertNull(history.current.selectedLayerId)
    }

    @Test
    fun `new edit after undo clears redo stack`() {
        var history = EditorHistoryState()
        history = EditorReducer.reduce(history, EditorAction.AddTextLayer("ONE"))
        history = EditorReducer.reduce(history, EditorAction.AddTextLayer("TWO"))
        assertEquals(2, history.current.textLayers.size)

        history = EditorReducer.reduce(history, EditorAction.Undo)
        assertTrue(history.canRedo)
        assertEquals(1, history.current.textLayers.size)

        history = EditorReducer.reduce(history, EditorAction.SetAspectRatio(AspectRatioPreset.SQUARE_1_1))
        assertFalse(history.canRedo)
        assertEquals(AspectRatioPreset.SQUARE_1_1, history.current.aspectRatio)
    }

    @Test
    fun `undo stack is bounded to 40 entries`() {
        var history = EditorHistoryState()
        repeat(55) { i ->
            history = EditorReducer.reduce(history, EditorAction.AddTextLayer("L$i"))
        }
        assertEquals(40, history.undoStack.size)
    }

    @Test
    fun `apply color deduplicates and caps recent colors`() {
        var history = EditorHistoryState()
        history = EditorReducer.reduce(history, EditorAction.AddTextLayer("COLOR"))
        val id = history.current.selectedLayerId!!

        val palette = listOf(0xFF111111, 0xFF222222, 0xFF333333, 0xFF444444, 0xFF555555, 0xFF666666, 0xFF777777, 0xFF888888, 0xFF999999)
        palette.forEach { argb ->
            history = EditorReducer.reduce(history, EditorAction.ApplyLayerColor(id, argb.toInt()))
        }
        assertEquals(8, history.current.recentColors.size)
        assertEquals(0xFF999999.toInt(), history.current.recentColors.first())

        // Re-applying existing color moves it to front without duplicating
        history = EditorReducer.reduce(history, EditorAction.ApplyLayerColor(id, 0xFF555555.toInt()))
        assertEquals(8, history.current.recentColors.size)
        assertEquals(0xFF555555.toInt(), history.current.recentColors.first())
    }
}
