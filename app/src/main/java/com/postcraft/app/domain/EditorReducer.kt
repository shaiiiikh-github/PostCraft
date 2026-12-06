package com.postcraft.app.domain

import java.util.UUID

sealed interface EditorAction {
    data class SetAspectRatio(val ratio: AspectRatioPreset) : EditorAction
    data class ToggleSafeZones(val enabled: Boolean) : EditorAction

    data class SetBackground(val background: BackgroundSource) : EditorAction
    data class UpdatePhotoTransformPreview(
        val scale: Float,
        val panX: Float,
        val panY: Float
    ) : EditorAction
    data class CommitPhotoTransform(val previousState: EditorState) : EditorAction
    data object ResetPhotoTransform : EditorAction

    data class SetOverlayMode(val mode: OverlayMode) : EditorAction
    data class SetOverlayColor(val colorArgb: Int) : EditorAction
    data class SetOverlayOpacityPreview(val opacity: Float) : EditorAction
    data class CommitOverlayOpacity(val previousState: EditorState) : EditorAction
    data class SetOverlayGradientFade(val enabled: Boolean) : EditorAction

    data class AddTextLayer(val initialText: String = "YOUR QUOTE HERE") : EditorAction
    data class SelectTextLayer(val layerId: String?) : EditorAction
    data class UpdateTextLayer(
        val layerId: String,
        val recordUndo: Boolean = true,
        val transform: (TextLayer) -> TextLayer
    ) : EditorAction
    data class CommitLayerGesture(val previousState: EditorState) : EditorAction
    data class DuplicateTextLayer(val layerId: String) : EditorAction
    data class DeleteTextLayer(val layerId: String) : EditorAction
    data class BringLayerToFront(val layerId: String) : EditorAction

    data class ApplyLayerColor(val layerId: String, val colorArgb: Int) : EditorAction
    data class SetEyedropperActive(val active: Boolean) : EditorAction

    data object Undo : EditorAction
    data object Redo : EditorAction
    data class ReplaceState(val newState: EditorState, val clearHistory: Boolean = true) : EditorAction
}

data class EditorHistoryState(
    val current: EditorState = EditorState(),
    val undoStack: List<EditorState> = emptyList(),
    val redoStack: List<EditorState> = emptyList()
) {
    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
}

object EditorReducer {
    private const val MAX_HISTORY = 40

    fun reduce(history: EditorHistoryState, action: EditorAction): EditorHistoryState {
        val current = history.current
        return when (action) {
            is EditorAction.SetAspectRatio -> {
                if (current.aspectRatio == action.ratio) return history
                val updatedBg = when (val bg = current.background) {
                    is BackgroundSource.Photo -> RatioRefitMath.refitPhoto(bg)
                    else -> bg
                }
                val updatedLayers = RatioRefitMath.refitTextLayers(
                    current.textLayers,
                    current.aspectRatio,
                    action.ratio
                )
                val safeZones = if (action.ratio.supportsSafeZones) current.showSafeZones else false
                pushUndo(
                    history,
                    current.copy(
                        aspectRatio = action.ratio,
                        background = updatedBg,
                        textLayers = updatedLayers,
                        showSafeZones = safeZones
                    )
                )
            }

            is EditorAction.ToggleSafeZones -> {
                history.copy(current = current.copy(showSafeZones = action.enabled))
            }

            is EditorAction.SetBackground -> {
                pushUndo(
                    history,
                    current.copy(
                        background = action.background,
                        isEyedropperActive = false
                    )
                )
            }

            is EditorAction.UpdatePhotoTransformPreview -> {
                val bg = current.background as? BackgroundSource.Photo ?: return history
                val updated = bg.copy(
                    scale = action.scale.coerceIn(1f, 6f),
                    panX = action.panX.coerceIn(-1f, 1f),
                    panY = action.panY.coerceIn(-1f, 1f)
                )
                history.copy(current = current.copy(background = updated))
            }

            is EditorAction.CommitPhotoTransform -> {
                commitPreGestureSnapshot(history, action.previousState)
            }

            is EditorAction.ResetPhotoTransform -> {
                val bg = current.background as? BackgroundSource.Photo ?: return history
                if (bg.scale == 1f && bg.panX == 0f && bg.panY == 0f) return history
                pushUndo(history, current.copy(background = bg.copy(scale = 1f, panX = 0f, panY = 0f)))
            }

            is EditorAction.SetOverlayMode -> {
                if (current.overlay.mode == action.mode) return history
                pushUndo(
                    history,
                    current.copy(overlay = current.overlay.copy(mode = action.mode))
                )
            }

            is EditorAction.SetOverlayColor -> {
                val targetOpacity = if (current.overlay.mode == OverlayMode.NONE && current.overlay.opacity <= 0.01f) {
                    0.55f
                } else {
                    current.overlay.opacity
                }
                val updatedOverlay = current.overlay.copy(
                    mode = OverlayMode.COLOR,
                    colorArgb = action.colorArgb,
                    opacity = targetOpacity
                )
                if (updatedOverlay == current.overlay) return history
                pushUndo(history, current.copy(overlay = updatedOverlay))
            }

            is EditorAction.SetOverlayOpacityPreview -> {
                val clamped = action.opacity.coerceIn(0f, 1f)
                history.copy(current = current.copy(overlay = current.overlay.copy(opacity = clamped)))
            }

            is EditorAction.CommitOverlayOpacity -> {
                commitPreGestureSnapshot(history, action.previousState)
            }

            is EditorAction.SetOverlayGradientFade -> {
                if (current.overlay.isGradientFade == action.enabled) return history
                pushUndo(
                    history,
                    current.copy(overlay = current.overlay.copy(isGradientFade = action.enabled))
                )
            }

            is EditorAction.AddTextLayer -> {
                val offset = (current.textLayers.size % 4) * 0.06f
                val newLayer = TextLayer(
                    id = "layer_${UUID.randomUUID()}",
                    text = action.initialText,
                    centerY = offset
                )
                pushUndo(
                    history,
                    current.copy(
                        textLayers = current.textLayers + newLayer,
                        selectedLayerId = newLayer.id,
                        isEyedropperActive = false
                    )
                )
            }

            is EditorAction.SelectTextLayer -> {
                if (current.selectedLayerId == action.layerId) return history
                history.copy(current = current.copy(selectedLayerId = action.layerId))
            }

            is EditorAction.UpdateTextLayer -> {
                val idx = current.textLayers.indexOfFirst { it.id == action.layerId }
                if (idx < 0) return history
                val updatedList = current.textLayers.toMutableList()
                val modified = action.transform(updatedList[idx])
                if (modified == updatedList[idx]) return history
                updatedList[idx] = modified
                val next = current.copy(textLayers = updatedList)
                if (action.recordUndo) pushUndo(history, next) else history.copy(current = next)
            }

            is EditorAction.CommitLayerGesture -> {
                commitPreGestureSnapshot(history, action.previousState)
            }

            is EditorAction.DuplicateTextLayer -> {
                val source = current.textLayers.firstOrNull { it.id == action.layerId } ?: return history
                val copy = source.copy(
                    id = "layer_${UUID.randomUUID()}",
                    centerX = (source.centerX + 0.04f).coerceIn(-0.42f, 0.42f),
                    centerY = (source.centerY + 0.05f).coerceIn(-0.42f, 0.42f)
                )
                pushUndo(
                    history,
                    current.copy(
                        textLayers = current.textLayers + copy,
                        selectedLayerId = copy.id
                    )
                )
            }

            is EditorAction.DeleteTextLayer -> {
                val remaining = current.textLayers.filterNot { it.id == action.layerId }
                if (remaining.size == current.textLayers.size) return history
                val nextSelected = if (current.selectedLayerId == action.layerId) {
                    remaining.lastOrNull()?.id
                } else {
                    current.selectedLayerId
                }
                pushUndo(
                    history,
                    current.copy(
                        textLayers = remaining,
                        selectedLayerId = nextSelected
                    )
                )
            }

            is EditorAction.BringLayerToFront -> {
                val target = current.textLayers.firstOrNull { it.id == action.layerId } ?: return history
                if (current.textLayers.lastOrNull()?.id == action.layerId) return history
                val reordered = current.textLayers.filterNot { it.id == action.layerId } + target
                pushUndo(history, current.copy(textLayers = reordered))
            }

            is EditorAction.ApplyLayerColor -> {
                val idx = current.textLayers.indexOfFirst { it.id == action.layerId }
                if (idx < 0) return history
                val updatedList = current.textLayers.toMutableList()
                updatedList[idx] = updatedList[idx].copy(colorArgb = action.colorArgb)
                val updatedRecent = (listOf(action.colorArgb) + current.recentColors)
                    .distinct()
                    .take(8)
                pushUndo(
                    history,
                    current.copy(
                        textLayers = updatedList,
                        recentColors = updatedRecent,
                        isEyedropperActive = false
                    )
                )
            }

            is EditorAction.SetEyedropperActive -> {
                history.copy(current = current.copy(isEyedropperActive = action.active))
            }

            is EditorAction.Undo -> {
                if (history.undoStack.isEmpty()) return history
                val previous = history.undoStack.last()
                history.copy(
                    current = previous.copy(isEyedropperActive = false),
                    undoStack = history.undoStack.dropLast(1),
                    redoStack = (history.redoStack + current).takeLast(MAX_HISTORY)
                )
            }

            is EditorAction.Redo -> {
                if (history.redoStack.isEmpty()) return history
                val next = history.redoStack.last()
                history.copy(
                    current = next.copy(isEyedropperActive = false),
                    undoStack = (history.undoStack + current).takeLast(MAX_HISTORY),
                    redoStack = history.redoStack.dropLast(1)
                )
            }

            is EditorAction.ReplaceState -> {
                if (action.clearHistory) {
                    EditorHistoryState(current = action.newState)
                } else {
                    pushUndo(history, action.newState)
                }
            }
        }
    }

    private fun pushUndo(history: EditorHistoryState, next: EditorState): EditorHistoryState {
        if (next == history.current) return history
        return EditorHistoryState(
            current = next,
            undoStack = (history.undoStack + history.current.copy(isEyedropperActive = false))
                .takeLast(MAX_HISTORY),
            redoStack = emptyList()
        )
    }

    private fun commitPreGestureSnapshot(
        history: EditorHistoryState,
        previousState: EditorState
    ): EditorHistoryState {
        if (previousState == history.current) return history
        return history.copy(
            undoStack = (history.undoStack + previousState.copy(isEyedropperActive = false))
                .takeLast(MAX_HISTORY),
            redoStack = emptyList()
        )
    }
}
