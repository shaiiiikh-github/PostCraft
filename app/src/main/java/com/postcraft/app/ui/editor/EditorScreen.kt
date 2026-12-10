package com.postcraft.app.ui.editor

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.postcraft.app.R
import com.postcraft.app.data.ExportOptions
import com.postcraft.app.data.PostCraftRenderer
import com.postcraft.app.domain.BackgroundSource
import com.postcraft.app.domain.EditorAction
import com.postcraft.app.domain.TextEffect
import com.postcraft.app.domain.TextLayer
import com.postcraft.app.ui.components.AlignmentGridOverlay
import com.postcraft.app.ui.components.EyedropperOverlay
import com.postcraft.app.ui.components.InlineTextEditOverlay
import com.postcraft.app.ui.components.SafeZoneGuideOverlay
import com.postcraft.app.ui.editor.panels.ColorPanel
import com.postcraft.app.ui.editor.panels.ExportSheet
import com.postcraft.app.ui.editor.panels.FontStripPanel
import com.postcraft.app.ui.editor.panels.OverlayPanel
import com.postcraft.app.ui.editor.panels.PhotoPanel
import com.postcraft.app.ui.editor.panels.RatioPanel
import com.postcraft.app.ui.editor.panels.TextPanel
import com.postcraft.app.util.AlignmentSnapHelper
import com.postcraft.app.util.GeometryUtils
import com.postcraft.app.util.SnapGuideState

enum class EditorToolTab(
    @StringRes val labelRes: Int,
    val icon: ImageVector
) {
    PHOTO(R.string.tab_photo, Icons.Outlined.PhotoLibrary),
    OVERLAY(R.string.tab_overlay, Icons.Outlined.Contrast),
    TEXT(R.string.tab_text, Icons.Outlined.Title),
    FONT(R.string.tab_font, Icons.Outlined.FontDownload),
    COLOR(R.string.tab_color, Icons.Outlined.Palette),
    RATIO(R.string.tab_ratio, Icons.Outlined.AspectRatio)
}

@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    onNavigateBack: () -> Unit,
    onPickPhoto: () -> Unit,
    onTakePhoto: () -> Unit,
    modifier: Modifier = Modifier
) {
    val history by viewModel.history.collectAsStateWithLifecycle()
    val state = history.current
    val photoBitmap by viewModel.photoBitmap.collectAsStateWithLifecycle()
    val isLoadingPhoto by viewModel.isLoadingPhoto.collectAsStateWithLifecycle()
    val isExporting by viewModel.isExporting.collectAsStateWithLifecycle()

    var activeTab by rememberSaveable { mutableStateOf(EditorToolTab.TEXT) }
    var editingLayerId by rememberSaveable { mutableStateOf<String?>(null) }
    var showExportSheet by rememberSaveable { mutableStateOf(false) }
    var pendingSaveOptions by remember { mutableStateOf<ExportOptions?>(null) }
    var activeSnapGuides by remember { mutableStateOf<SnapGuideState?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val defaultText = stringResource(R.string.text_default_content)
    val shareChooserTitle = stringResource(R.string.export_share_chooser_title)
    val storageDeniedMsg = stringResource(R.string.storage_permission_denied)
    val context = LocalContext.current
    val view = LocalView.current
    val typefaceCache = viewModel.typefaceCache

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val opts = pendingSaveOptions
        pendingSaveOptions = null
        if (granted && opts != null) {
            viewModel.exportToGallery(opts) { success ->
                if (success) showExportSheet = false
            }
        } else if (!granted) {
            viewModel.notifyMessage(storageDeniedMsg)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.uiMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .safeDrawingPadding()
            ) {
                // Top bar: Back, Undo/Redo, Ratio chip, Safe zone toggle, Export
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back)
                            )
                        }
                        IconButton(
                            onClick = { viewModel.dispatch(EditorAction.Undo) },
                            enabled = history.canUndo
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Undo,
                                contentDescription = stringResource(R.string.cd_undo)
                            )
                        }
                        IconButton(
                            onClick = { viewModel.dispatch(EditorAction.Redo) },
                            enabled = history.canRedo
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Redo,
                                contentDescription = stringResource(R.string.cd_redo)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val ratioCd = stringResource(R.string.ratio_button_cd)
                        FilledTonalButton(
                            onClick = { activeTab = EditorToolTab.RATIO },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.semantics { contentDescription = ratioCd }
                        ) {
                            Text(
                                text = state.aspectRatio.shortLabel,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        if (state.aspectRatio.supportsSafeZones) {
                            IconButton(
                                onClick = {
                                    viewModel.dispatch(EditorAction.ToggleSafeZones(!state.showSafeZones))
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CropFree,
                                    contentDescription = stringResource(R.string.cd_safe_zone),
                                    tint = if (state.showSafeZones) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                        Button(
                            onClick = { showExportSheet = true },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(text = stringResource(R.string.action_export))
                        }
                    }
                }

                // Center WYSIWYG Canvas fitted to available viewport
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val density = LocalDensity.current
                    val maxWpx = with(density) { maxWidth.toPx() }
                    val maxHpx = with(density) { maxHeight.toPx() }
                    val targetAspect = state.aspectRatio.aspectFloat
                    val (boxWpx, boxHpx) = remember(maxWpx, maxHpx, targetAspect) {
                        val scaleByWidth = maxWpx / targetAspect
                        if (scaleByWidth <= maxHpx) {
                            maxWpx to scaleByWidth
                        } else {
                            (maxHpx * targetAspect) to maxHpx
                        }
                    }
                    val boxWdp = with(density) { boxWpx.toDp() }
                    val boxHdp = with(density) { boxHpx.toDp() }

                    val latestState by rememberUpdatedState(state)
                    val latestPhotoBitmap by rememberUpdatedState(photoBitmap)
                    val latestTab by rememberUpdatedState(activeTab)

                    Box(
                        modifier = Modifier
                            .size(boxWdp, boxHdp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outline,
                                RoundedCornerShape(6.dp)
                            )
                            .pointerInput(boxWpx, boxHpx) {
                                detectTapGestures(
                                    onTap = { tapOffset ->
                                        val hit = findTopHitLayer(
                                            tapOffset.x,
                                            tapOffset.y,
                                            latestState.textLayers,
                                            boxWpx,
                                            boxHpx,
                                            typefaceCache::resolveTypeface
                                        )
                                        viewModel.dispatch(EditorAction.SelectTextLayer(hit?.id))
                                    },
                                    onDoubleTap = { tapOffset ->
                                        val hit = findTopHitLayer(
                                            tapOffset.x,
                                            tapOffset.y,
                                            latestState.textLayers,
                                            boxWpx,
                                            boxHpx,
                                            typefaceCache::resolveTypeface
                                        ) ?: latestState.selectedLayer
                                        if (hit != null) {
                                            viewModel.dispatch(EditorAction.SelectTextLayer(hit.id))
                                            editingLayerId = hit.id
                                        }
                                    }
                                )
                            }
                            .pointerInput(boxWpx, boxHpx) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val preGestureState = latestState
                                    val hitLayer = findTopHitLayer(
                                        down.position.x,
                                        down.position.y,
                                        preGestureState.textLayers,
                                        boxWpx,
                                        boxHpx,
                                        typefaceCache::resolveTypeface
                                    )
                                    val targetLayer = hitLayer ?: if (latestTab != EditorToolTab.PHOTO) {
                                        preGestureState.selectedLayer
                                    } else {
                                        null
                                    }

                                    if (targetLayer != null) {
                                        if (preGestureState.selectedLayerId != targetLayer.id) {
                                            viewModel.dispatch(EditorAction.SelectTextLayer(targetLayer.id))
                                        }
                                        var rawCx = targetLayer.centerX
                                        var rawCy = targetLayer.centerY
                                        var scale = targetLayer.scale
                                        var rawRot = targetLayer.rotationDegrees
                                        var currentGuides = SnapGuideState()
                                        var moved = false

                                        try {
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                if (event.changes.none { it.pressed }) break
                                                val zoom = event.calculateZoom()
                                                val pan = event.calculatePan()
                                                val rotation = event.calculateRotation()
                                                if (zoom != 1f || pan.x != 0f || pan.y != 0f || rotation != 0f) {
                                                    moved = true
                                                    rawCx = (rawCx + pan.x / boxWpx).coerceIn(-0.48f, 0.48f)
                                                    rawCy = (rawCy + pan.y / boxHpx).coerceIn(-0.48f, 0.48f)
                                                    scale = (scale * zoom).coerceIn(0.35f, 4.5f)
                                                    rawRot = AlignmentSnapHelper.normalizeAngle(rawRot + rotation)

                                                    val snapResult = AlignmentSnapHelper.snap(
                                                        rawX = rawCx,
                                                        rawY = rawCy,
                                                        rawRotationDegrees = rawRot,
                                                        previousGuides = currentGuides,
                                                        checkRotation = rotation != 0f
                                                    )
                                                    currentGuides = snapResult.guides
                                                    activeSnapGuides = snapResult.guides
                                                    if (snapResult.shouldTriggerHaptic) {
                                                        triggerSnapHaptic(context, view)
                                                    }

                                                    viewModel.dispatch(
                                                        EditorAction.UpdateTextLayer(
                                                            layerId = targetLayer.id,
                                                            recordUndo = false
                                                        ) {
                                                            it.copy(
                                                                centerX = snapResult.x,
                                                                centerY = snapResult.y,
                                                                scale = scale,
                                                                rotationDegrees = snapResult.rotationDegrees
                                                            )
                                                        }
                                                    )
                                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                                }
                                            }
                                        } finally {
                                            activeSnapGuides = null
                                        }
                                        if (moved) {
                                            viewModel.dispatch(EditorAction.CommitLayerGesture(preGestureState))
                                        }
                                    } else {
                                        val bgSnapshot = preGestureState.background as? BackgroundSource.Photo
                                            ?: return@awaitEachGesture
                                        var currentScale = bgSnapshot.scale
                                        var currentPanX = bgSnapshot.panX
                                        var currentPanY = bgSnapshot.panY
                                        var moved = false

                                        while (true) {
                                            val event = awaitPointerEvent()
                                            if (event.changes.none { it.pressed }) break
                                            val zoomChange = event.calculateZoom()
                                            val panChange = event.calculatePan()
                                            if (zoomChange != 1f || panChange.x != 0f || panChange.y != 0f) {
                                                moved = true
                                                currentScale = (currentScale * zoomChange).coerceIn(1f, 6f)
                                                val bmp = latestPhotoBitmap
                                                if (bmp != null) {
                                                    val metrics = GeometryUtils.computePhotoMetrics(
                                                        photoWidth = bmp.width,
                                                        photoHeight = bmp.height,
                                                        canvasWidth = boxWpx,
                                                        canvasHeight = boxHpx,
                                                        photo = bgSnapshot.copy(scale = currentScale)
                                                    )
                                                    if (metrics.excessX > 1f) {
                                                        currentPanX = (currentPanX + panChange.x / metrics.excessX)
                                                            .coerceIn(-1f, 1f)
                                                    }
                                                    if (metrics.excessY > 1f) {
                                                        currentPanY = (currentPanY + panChange.y / metrics.excessY)
                                                            .coerceIn(-1f, 1f)
                                                    }
                                                }
                                                viewModel.dispatch(
                                                    EditorAction.UpdatePhotoTransformPreview(
                                                        scale = currentScale,
                                                        panX = currentPanX,
                                                        panY = currentPanY
                                                    )
                                                )
                                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                                            }
                                        }
                                        if (moved) {
                                            viewModel.dispatch(EditorAction.CommitPhotoTransform(preGestureState))
                                        }
                                    }
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawIntoCanvas { composeCanvas ->
                                PostCraftRenderer.render(
                                    canvas = composeCanvas.nativeCanvas,
                                    widthPx = size.width.toInt(),
                                    heightPx = size.height.toInt(),
                                    state = state,
                                    photoBitmap = photoBitmap,
                                    typefaceResolver = typefaceCache::resolveTypeface
                                )
                            }

                            // Non-exported selection frame for active text layer
                            val selected = state.selectedLayer
                            if (selected != null && selected.text.isNotBlank()) {
                                val bounds = PostCraftRenderer.measureLayerBounds(
                                    canvasWidth = size.width,
                                    layer = selected,
                                    typeface = typefaceCache.resolveTypeface(selected.fontId)
                                )
                                val cx = size.width * (0.5f + selected.centerX)
                                val cy = size.height * (0.5f + selected.centerY)
                                val w = bounds.widthPx * selected.scale + 24f
                                val h = bounds.heightPx * selected.scale + 18f
                                rotate(degrees = selected.rotationDegrees, pivot = Offset(cx, cy)) {
                                    drawRect(
                                        color = Color.White.copy(alpha = 0.85f),
                                        topLeft = Offset(cx - w / 2f, cy - h / 2f),
                                        size = Size(w, h),
                                        style = Stroke(
                                            width = 2f,
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                                        )
                                    )
                                }
                            }
                        }

                        if (state.showSafeZones && state.aspectRatio.supportsSafeZones) {
                            SafeZoneGuideOverlay()
                        }

                        activeSnapGuides?.let { guides ->
                            AlignmentGridOverlay(guides = guides)
                        }

                        if (state.isEyedropperActive) {
                            EyedropperOverlay(
                                state = state,
                                photoBitmap = photoBitmap,
                                canvasWidthPx = boxWpx.toInt(),
                                canvasHeightPx = boxHpx.toInt(),
                                onColorPicked = { pickedArgb ->
                                    state.selectedLayerId?.let { id ->
                                        viewModel.dispatch(EditorAction.ApplyLayerColor(id, pickedArgb))
                                    } ?: viewModel.dispatch(EditorAction.SetEyedropperActive(false))
                                }
                            )
                        }

                        if (isLoadingPhoto) {
                            CircularProgressIndicator(
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                }

                // Contextual panel for active tool tab
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    when (activeTab) {
                        EditorToolTab.PHOTO -> PhotoPanel(
                            background = state.background,
                            onPickPhoto = onPickPhoto,
                            onTakePhoto = onTakePhoto,
                            onResetTransform = { viewModel.dispatch(EditorAction.ResetPhotoTransform) },
                            onSelectBackground = { bg -> viewModel.dispatch(EditorAction.SetBackground(bg)) }
                        )

                        EditorToolTab.OVERLAY -> OverlayPanel(
                            state = state,
                            overlay = state.overlay,
                            onSelectMode = { mode -> viewModel.dispatch(EditorAction.SetOverlayMode(mode)) },
                            onSelectColor = { argb -> viewModel.dispatch(EditorAction.SetOverlayColor(argb)) },
                            onOpacityPreview = { opacity ->
                                viewModel.dispatch(EditorAction.SetOverlayOpacityPreview(opacity))
                            },
                            onOpacityCommit = { snapshot ->
                                viewModel.dispatch(EditorAction.CommitOverlayOpacity(snapshot))
                            },
                            onToggleGradientFade = { enabled ->
                                viewModel.dispatch(EditorAction.SetOverlayGradientFade(enabled))
                            }
                        )

                        EditorToolTab.TEXT -> TextPanel(
                            state = state,
                            layers = state.textLayers,
                            selectedLayer = state.selectedLayer,
                            onAddLayer = { viewModel.dispatch(EditorAction.AddTextLayer(defaultText)) },
                            onSelectLayer = { id -> viewModel.dispatch(EditorAction.SelectTextLayer(id)) },
                            onEditSelectedText = { editingLayerId = state.selectedLayer?.id },
                            onDuplicateSelected = {
                                state.selectedLayerId?.let { id ->
                                    viewModel.dispatch(EditorAction.DuplicateTextLayer(id))
                                }
                            },
                            onDeleteSelected = {
                                state.selectedLayerId?.let { id ->
                                    viewModel.dispatch(EditorAction.DeleteTextLayer(id))
                                }
                            },
                            onBringSelectedToFront = {
                                state.selectedLayerId?.let { id ->
                                    viewModel.dispatch(EditorAction.BringLayerToFront(id))
                                }
                            },
                            onUpdateSelected = { recordUndo, transform ->
                                state.selectedLayerId?.let { id ->
                                    viewModel.dispatch(
                                        EditorAction.UpdateTextLayer(
                                            layerId = id,
                                            recordUndo = recordUndo,
                                            transform = transform
                                        )
                                    )
                                }
                            },
                            onCommitSliderSnapshot = { snapshot ->
                                viewModel.dispatch(EditorAction.CommitLayerGesture(snapshot))
                            }
                        )

                        EditorToolTab.FONT -> FontStripPanel(
                            selectedLayer = state.selectedLayer,
                            fontFamilyResolver = typefaceCache::resolveComposeFontFamily,
                            onSelectFont = { spec ->
                                state.selectedLayerId?.let { id ->
                                    viewModel.dispatch(
                                        EditorAction.UpdateTextLayer(
                                            layerId = id,
                                            recordUndo = true
                                        ) { layer ->
                                            layer.copy(
                                                fontId = spec.id,
                                                uppercase = spec.defaultUppercase,
                                                letterSpacingEm = spec.defaultLetterSpacingEm,
                                                effect = if (spec.recommendsNeonGlow && layer.effect == TextEffect.NONE) {
                                                    TextEffect.NEON_GLOW
                                                } else if (!spec.recommendsNeonGlow && layer.effect == TextEffect.NEON_GLOW) {
                                                    TextEffect.NONE
                                                } else {
                                                    layer.effect
                                                }
                                            )
                                        }
                                    )
                                }
                            }
                        )

                        EditorToolTab.COLOR -> ColorPanel(
                            selectedLayer = state.selectedLayer,
                            recentColors = state.recentColors,
                            isEyedropperActive = state.isEyedropperActive,
                            onSelectColor = { argb ->
                                state.selectedLayerId?.let { id ->
                                    viewModel.dispatch(EditorAction.ApplyLayerColor(id, argb))
                                }
                            },
                            onToggleEyedropper = { active ->
                                viewModel.dispatch(EditorAction.SetEyedropperActive(active))
                            }
                        )

                        EditorToolTab.RATIO -> RatioPanel(
                            selectedRatio = state.aspectRatio,
                            showSafeZones = state.showSafeZones,
                            onSelectRatio = { ratio -> viewModel.dispatch(EditorAction.SetAspectRatio(ratio)) },
                            onToggleSafeZones = { enabled ->
                                viewModel.dispatch(EditorAction.ToggleSafeZones(enabled))
                            }
                        )

                        else -> Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(activeTab.labelRes),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Bottom tool tab bar
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    EditorToolTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = activeTab == tab,
                            onClick = {
                                if (state.isEyedropperActive) {
                                    viewModel.dispatch(EditorAction.SetEyedropperActive(false))
                                }
                                activeTab = tab
                            },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(tab.labelRes),
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }
        }

        val editingLayer = state.textLayers.firstOrNull { it.id == editingLayerId }
        if (editingLayer != null) {
            InlineTextEditOverlay(
                layer = editingLayer,
                onDismiss = { editingLayerId = null },
                onConfirm = { updatedText ->
                    viewModel.dispatch(
                        EditorAction.UpdateTextLayer(
                            layerId = editingLayer.id,
                            recordUndo = true
                        ) { it.copy(text = updatedText) }
                    )
                    editingLayerId = null
                }
            )
        }

        if (showExportSheet) {
            ExportSheet(
                aspectRatio = state.aspectRatio,
                isExporting = isExporting,
                onDismiss = { showExportSheet = false },
                onSaveToGallery = { options ->
                    val needsLegacyPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.WRITE_EXTERNAL_STORAGE
                        ) != PackageManager.PERMISSION_GRANTED
                    if (needsLegacyPerm) {
                        pendingSaveOptions = options
                        storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    } else {
                        viewModel.exportToGallery(options) { success ->
                            if (success) showExportSheet = false
                        }
                    }
                },
                onShare = { options ->
                    viewModel.prepareShare(options) { uri, mimeType ->
                        showExportSheet = false
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = mimeType
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, shareChooserTitle))
                    }
                }
            )
        }
    }
}

private fun findTopHitLayer(
    px: Float,
    py: Float,
    layers: List<TextLayer>,
    canvasWidth: Float,
    canvasHeight: Float,
    typefaceResolver: (String) -> android.graphics.Typeface
): TextLayer? {
    for (layer in layers.asReversed()) {
        val bounds = PostCraftRenderer.measureLayerBounds(
            canvasWidth = canvasWidth,
            layer = layer,
            typeface = typefaceResolver(layer.fontId)
        )
        if (GeometryUtils.hitTestLayer(
                px = px,
                py = py,
                layer = layer,
                canvasWidth = canvasWidth,
                canvasHeight = canvasHeight,
                boxWidth = bounds.widthPx + 32f,
                boxHeight = bounds.heightPx + 32f
            )
        ) {
            return layer
        }
    }
    return null
}

private fun triggerSnapHaptic(context: Context, view: View) {
    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }
        if (vibrator?.hasVibrator() == true) {
            val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
            } else {
                VibrationEffect.createOneShot(12L, 75)
            }
            vibrator.vibrate(effect)
        }
    }
}
