package com.postcraft.app.ui.editor

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.postcraft.app.R
import com.postcraft.app.data.ExportOptions
import com.postcraft.app.data.ExportRepository
import com.postcraft.app.data.FontTypefaceCache
import com.postcraft.app.data.ImageDecoderHelper
import com.postcraft.app.domain.BackgroundSource
import com.postcraft.app.domain.EditorAction
import com.postcraft.app.domain.EditorHistoryState
import com.postcraft.app.domain.EditorReducer
import com.postcraft.app.domain.EditorState
import com.postcraft.app.domain.OverlayConfig
import com.postcraft.app.domain.OverlayMode
import com.postcraft.app.domain.SamplePresets
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class EditorViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val _history = MutableStateFlow(loadInitialHistory())
    val history: StateFlow<EditorHistoryState> = _history.asStateFlow()

    private val _photoBitmap = MutableStateFlow<Bitmap?>(null)
    val photoBitmap: StateFlow<Bitmap?> = _photoBitmap.asStateFlow()

    private val _isLoadingPhoto = MutableStateFlow(false)
    val isLoadingPhoto: StateFlow<Boolean> = _isLoadingPhoto.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    private val _uiMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val uiMessages: SharedFlow<String> = _uiMessages.asSharedFlow()

    val typefaceCache: FontTypefaceCache = FontTypefaceCache(application)

    private var loadedUriString: String? = null

    init {
        val bg = _history.value.current.background
        if (bg is BackgroundSource.Photo) {
            loadPhotoIfNeeded(bg.uriString)
        }
    }

    fun dispatch(action: EditorAction) {
        val next = EditorReducer.reduce(_history.value, action)
        _history.value = next
        persistState(next.current)

        val bg = next.current.background
        if (bg is BackgroundSource.Photo) {
            loadPhotoIfNeeded(bg.uriString)
        } else if (loadedUriString != null) {
            loadedUriString = null
            _photoBitmap.value = null
        }
    }

    fun startWithPhoto(uri: Uri) {
        val state = EditorState(
            background = BackgroundSource.Photo(uriString = uri.toString()),
            overlay = OverlayConfig(mode = OverlayMode.BLACK, opacity = 0.75f)
        )
        dispatch(EditorAction.ReplaceState(state, clearHistory = true))
    }

    fun startWithSharedPhoto(sourceUri: Uri) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            _isLoadingPhoto.value = true
            val persisted = ImageDecoderHelper.persistSharedImageUri(app, sourceUri)
            _isLoadingPhoto.value = false
            startWithPhoto(persisted ?: sourceUri)
        }
    }

    fun setPhoto(uri: Uri) {
        dispatch(EditorAction.SetBackground(BackgroundSource.Photo(uriString = uri.toString())))
    }

    fun startWithDemo() {
        dispatch(EditorAction.ReplaceState(SamplePresets.demoState(), clearHistory = true))
    }

    fun startWithGradient() {
        dispatch(EditorAction.ReplaceState(SamplePresets.gradientStarterState(), clearHistory = true))
    }

    fun createCameraImageUri(): Uri {
        val context = getApplication<Application>()
        val cameraDir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(cameraDir, "capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun notifyMessage(message: String) {
        _uiMessages.tryEmit(message)
    }

    fun exportToGallery(options: ExportOptions, onFinished: (Boolean) -> Unit) {
        if (_isExporting.value) return
        val app = getApplication<Application>()
        viewModelScope.launch {
            _isExporting.value = true
            val uri = ExportRepository.saveToGallery(
                context = app,
                state = _history.value.current,
                photoBitmap = _photoBitmap.value,
                typefaceCache = typefaceCache,
                options = options
            )
            _isExporting.value = false
            if (uri != null) {
                _uiMessages.tryEmit(app.getString(R.string.export_saved_success))
                onFinished(true)
            } else {
                _uiMessages.tryEmit(app.getString(R.string.export_failed))
                onFinished(false)
            }
        }
    }

    fun prepareShare(options: ExportOptions, onReady: (Uri, String) -> Unit) {
        if (_isExporting.value) return
        val app = getApplication<Application>()
        viewModelScope.launch {
            _isExporting.value = true
            val uri = ExportRepository.createShareUri(
                context = app,
                state = _history.value.current,
                photoBitmap = _photoBitmap.value,
                typefaceCache = typefaceCache,
                options = options
            )
            _isExporting.value = false
            if (uri != null) {
                onReady(uri, options.format.mimeType)
            } else {
                _uiMessages.tryEmit(app.getString(R.string.export_failed))
            }
        }
    }

    private fun loadPhotoIfNeeded(uriString: String) {
        if (uriString == loadedUriString && _photoBitmap.value != null) return
        loadedUriString = uriString
        viewModelScope.launch {
            _isLoadingPhoto.value = true
            val decoded = ImageDecoderHelper.loadDownsampledBitmap(
                getApplication(),
                uriString.toUri()
            )
            if (loadedUriString == uriString) {
                _photoBitmap.value = decoded
                if (decoded == null) {
                    val app = getApplication<Application>()
                    _uiMessages.tryEmit(app.getString(R.string.photo_load_failed))
                }
            }
            _isLoadingPhoto.value = false
        }
    }

    private fun loadInitialHistory(): EditorHistoryState {
        val raw = savedStateHandle.get<String>(KEY_EDITOR_STATE)
        val restored = raw?.let { EditorStateSerializer.fromJson(it) }
        return EditorHistoryState(current = restored ?: SamplePresets.demoState())
    }

    private fun persistState(state: EditorState) {
        savedStateHandle[KEY_EDITOR_STATE] = EditorStateSerializer.toJson(state)
    }

    companion object {
        private const val KEY_EDITOR_STATE = "postcraft_editor_state_json"
    }
}
