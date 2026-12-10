package com.postcraft.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.postcraft.app.domain.EditorAction
import com.postcraft.app.domain.EditorHistoryState
import com.postcraft.app.domain.EditorReducer
import com.postcraft.app.domain.SamplePresets

fun main() = application {
    var history by remember { mutableStateOf(EditorHistoryState(current = SamplePresets.demoState())) }
    val windowState = rememberWindowState(size = DpSize(1240.dp, 820.dp))

    Window(
        onCloseRequest = ::exitApplication,
        state = windowState,
        title = "PostCraft — Desktop Studio",
        onKeyEvent = { event ->
            if (event.type == KeyEventType.KeyDown && event.isCtrlPressed) {
                when (event.key) {
                    Key.Z -> {
                        val action = if (event.isShiftPressed) EditorAction.Redo else EditorAction.Undo
                        history = EditorReducer.reduce(history, action)
                        true
                    }
                    Key.Y -> {
                        history = EditorReducer.reduce(history, EditorAction.Redo)
                        true
                    }
                    else -> false
                }
            } else {
                false
            }
        }
    ) {
        DesktopPostCraftApp(
            history = history,
            onDispatch = { action ->
                history = EditorReducer.reduce(history, action)
            }
        )
    }
}
