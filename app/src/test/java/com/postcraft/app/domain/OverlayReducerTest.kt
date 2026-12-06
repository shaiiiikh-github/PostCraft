package com.postcraft.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlayReducerTest {

    @Test
    fun `default overlay matches reference design black 75 percent`() {
        val state = EditorState()
        assertEquals(OverlayMode.BLACK, state.overlay.mode)
        assertEquals(0.75f, state.overlay.opacity, 0.001f)
        assertFalse(state.overlay.isGradientFade)
    }

    @Test
    fun `overlay mode and fade updates push undoable states`() {
        var history = EditorHistoryState()
        history = EditorReducer.reduce(history, EditorAction.SetOverlayMode(OverlayMode.WHITE))
        assertEquals(OverlayMode.WHITE, history.current.overlay.mode)
        assertTrue(history.canUndo)

        history = EditorReducer.reduce(history, EditorAction.SetOverlayGradientFade(true))
        assertTrue(history.current.overlay.isGradientFade)

        history = EditorReducer.reduce(history, EditorAction.Undo)
        assertFalse(history.current.overlay.isGradientFade)
        history = EditorReducer.reduce(history, EditorAction.Undo)
        assertEquals(OverlayMode.BLACK, history.current.overlay.mode)
    }

    @Test
    fun `opacity slider preview updates live and commits single undo entry`() {
        var history = EditorHistoryState()
        val initial = history.current

        history = EditorReducer.reduce(history, EditorAction.SetOverlayOpacityPreview(0.5f))
        history = EditorReducer.reduce(history, EditorAction.SetOverlayOpacityPreview(0.3f))
        assertFalse(history.canUndo)
        assertEquals(0.3f, history.current.overlay.opacity, 0.001f)

        history = EditorReducer.reduce(history, EditorAction.CommitOverlayOpacity(initial))
        assertTrue(history.canUndo)
        history = EditorReducer.reduce(history, EditorAction.Undo)
        assertEquals(0.75f, history.current.overlay.opacity, 0.001f)
    }

    @Test
    fun `selecting custom overlay color switches mode to COLOR and is undoable`() {
        var history = EditorHistoryState()
        history = EditorReducer.reduce(history, EditorAction.SetOverlayMode(OverlayMode.NONE))
        history = EditorReducer.reduce(history, EditorAction.SetOverlayOpacityPreview(0f))

        val navy = 0xFF14213D.toInt()
        history = EditorReducer.reduce(history, EditorAction.SetOverlayColor(navy))
        assertEquals(OverlayMode.COLOR, history.current.overlay.mode)
        assertEquals(navy, history.current.overlay.colorArgb)
        assertTrue(history.current.overlay.opacity > 0.5f)

        history = EditorReducer.reduce(history, EditorAction.Undo)
        assertEquals(OverlayMode.NONE, history.current.overlay.mode)
    }
}
