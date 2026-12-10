package com.postcraft.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.FormatAlignRight
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Colorize
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FlipToFront
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.awtTransferable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.postcraft.app.domain.AspectRatioPreset
import com.postcraft.app.domain.BackgroundSource
import com.postcraft.app.domain.EditorAction
import com.postcraft.app.domain.EditorHistoryState
import com.postcraft.app.domain.EditorReducer
import com.postcraft.app.domain.EditorState
import com.postcraft.app.domain.OverlayConfig
import com.postcraft.app.domain.OverlayMode
import com.postcraft.app.domain.SamplePresets
import com.postcraft.app.domain.SharedFontCatalog
import com.postcraft.app.domain.TextAlignOption
import com.postcraft.app.domain.TextEffect
import com.postcraft.app.domain.TextLayer
import com.postcraft.app.util.AlignmentSnapHelper
import com.postcraft.app.util.ColorUtils
import com.postcraft.app.util.PhotoCropMath
import com.postcraft.app.util.SnapGuideState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Image
import org.jetbrains.skia.Surface as SkiaSurface
import java.awt.datatransfer.DataFlavor
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class DesktopInspectorTab(val label: String, val icon: ImageVector) {
    PHOTO("Photo", Icons.Outlined.PhotoLibrary),
    OVERLAY("Overlay", Icons.Outlined.Contrast),
    TEXT("Text", Icons.Outlined.Title),
    FONT("Font", Icons.Outlined.FontDownload),
    COLOR("Color", Icons.Outlined.Palette)
}

private val DesktopDarkColors = darkColorScheme(
    primary = Color(0xFFE8A87C),
    onPrimary = Color(0xFF141418),
    secondary = Color(0xFF8FB8DE),
    background = Color(0xFF0E0E11),
    onBackground = Color(0xFFF3F3F5),
    surface = Color(0xFF17171C),
    onSurface = Color(0xFFF3F3F5),
    surfaceContainerHigh = Color(0xFF222229),
    surfaceVariant = Color(0xFF222229),
    onSurfaceVariant = Color(0xFFB3B3BE),
    outline = Color(0xFF2E2E37)
)

private val DesktopLightColors = lightColorScheme(
    primary = Color(0xFFB86B3A),
    onPrimary = Color.White,
    secondary = Color(0xFF8FB8DE),
    background = Color(0xFFF7F6F3),
    onBackground = Color(0xFF18181D),
    surface = Color.White,
    onSurface = Color(0xFF18181D),
    surfaceContainerHigh = Color(0xFFECEAE4),
    surfaceVariant = Color(0xFFECEAE4),
    onSurfaceVariant = Color(0xFF5A5A66),
    outline = Color(0xFFDCD9D0)
)

@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
fun DesktopPostCraftApp(
    history: EditorHistoryState,
    onDispatch: (EditorAction) -> Unit
) {
    val fontCache = remember { DesktopFontCache() }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var darkTheme by remember { mutableStateOf(true) }
    var activeTab by remember { mutableStateOf(DesktopInspectorTab.TEXT) }
    var editingLayerId by remember { mutableStateOf<String?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }
    var activeSnapGuides by remember { mutableStateOf<SnapGuideState?>(null) }

    var loadedPhotoPath by remember { mutableStateOf<String?>(null) }
    var photoImage by remember { mutableStateOf<Image?>(null) }

    val state = history.current
    val bgPhoto = state.background as? BackgroundSource.Photo

    LaunchedEffect(bgPhoto?.uriString) {
        val path = bgPhoto?.uriString
        if (path == null) {
            loadedPhotoPath = null
            photoImage = null
        } else if (path != loadedPhotoPath) {
            loadedPhotoPath = path
            photoImage = withContext(Dispatchers.IO) { DesktopMediaHelper.loadSkiaImage(path) }
        }
    }

    fun openPhotoFile(file: File) {
        val next = EditorState(
            aspectRatio = state.aspectRatio,
            background = BackgroundSource.Photo(uriString = file.absolutePath),
            overlay = OverlayConfig(mode = OverlayMode.BLACK, opacity = 0.75f),
            textLayers = state.textLayers,
            selectedLayerId = state.selectedLayerId
        )
        onDispatch(EditorAction.ReplaceState(next, clearHistory = false))
    }

    val dropTarget = remember {
        object : DragAndDropTarget {
            override fun onDrop(event: DragAndDropEvent): Boolean {
                val transferable = event.awtTransferable
                if (!transferable.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) return false
                @Suppress("UNCHECKED_CAST")
                val files = transferable.getTransferData(DataFlavor.javaFileListFlavor) as? List<File>
                val firstImg = files?.firstOrNull { f ->
                    val name = f.name.lowercase(Locale.US)
                    name.endsWith(".jpg") || name.endsWith(".jpeg") ||
                        name.endsWith(".png") || name.endsWith(".webp") || name.endsWith(".bmp")
                } ?: return false
                openPhotoFile(firstImg)
                return true
            }
        }
    }

    MaterialTheme(colorScheme = if (darkTheme) DesktopDarkColors else DesktopLightColors) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .dragAndDropTarget(
                    shouldStartDragAndDrop = { true },
                    target = dropTarget
                )
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Desktop Top Studio Bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "PostCraft Studio",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedButton(
                                onClick = {
                                    DesktopMediaHelper.chooseImageFile()?.let { openPhotoFile(it) }
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Outlined.PhotoLibrary, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open Photo")
                            }
                            TextButton(
                                onClick = {
                                    onDispatch(EditorAction.ReplaceState(SamplePresets.demoState(), clearHistory = false))
                                }
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Demo")
                            }
                            IconButton(
                                onClick = { onDispatch(EditorAction.Undo) },
                                enabled = history.canUndo
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "Undo")
                            }
                            IconButton(
                                onClick = { onDispatch(EditorAction.Redo) },
                                enabled = history.canRedo
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.Redo, contentDescription = "Redo")
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AspectRatioPreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = state.aspectRatio == preset,
                                    onClick = { onDispatch(EditorAction.SetAspectRatio(preset)) },
                                    label = { Text(preset.shortLabel) }
                                )
                            }
                            if (state.aspectRatio.supportsSafeZones) {
                                IconButton(
                                    onClick = { onDispatch(EditorAction.ToggleSafeZones(!state.showSafeZones)) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CropFree,
                                        contentDescription = "Safe zones",
                                        tint = if (state.showSafeZones) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                            IconButton(onClick = { darkTheme = !darkTheme }) {
                                Icon(
                                    imageVector = if (darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                    contentDescription = "Toggle theme"
                                )
                            }
                            Button(
                                onClick = { showExportDialog = true },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Outlined.Download, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export")
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                // Split Studio Workspace: Canvas on left/center + Inspector Panel on right
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    // Canvas Viewport
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val density = LocalDensity.current
                        val maxWpx = with(density) { maxWidth.toPx() }
                        val maxHpx = with(density) { maxHeight.toPx() }
                        val targetAspect = state.aspectRatio.aspectFloat
                        val (boxWpx, boxHpx) = remember(maxWpx, maxHpx, targetAspect) {
                            val hByW = maxWpx / targetAspect
                            if (hByW <= maxHpx) maxWpx to hByW else (maxHpx * targetAspect) to maxHpx
                        }
                        val boxWdp = with(density) { boxWpx.toDp() }
                        val boxHdp = with(density) { boxHpx.toDp() }

                        val latestState by rememberUpdatedState(state)
                        val latestPhoto by rememberUpdatedState(photoImage)
                        val latestTab by rememberUpdatedState(activeTab)

                        Box(
                            modifier = Modifier
                                .size(boxWdp, boxHdp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                                .pointerInput(boxWpx, boxHpx) {
                                    detectTapGestures(
                                        onTap = { offset ->
                                            if (latestState.isEyedropperActive) return@detectTapGestures
                                            val hit = findTopHitDesktop(
                                                offset.x,
                                                offset.y,
                                                latestState.textLayers,
                                                boxWpx,
                                                boxHpx,
                                                fontCache
                                            )
                                            onDispatch(EditorAction.SelectTextLayer(hit?.id))
                                        },
                                        onDoubleTap = { offset ->
                                            if (latestState.isEyedropperActive) return@detectTapGestures
                                            val hit = findTopHitDesktop(
                                                offset.x,
                                                offset.y,
                                                latestState.textLayers,
                                                boxWpx,
                                                boxHpx,
                                                fontCache
                                            ) ?: latestState.selectedLayer
                                            if (hit != null) {
                                                onDispatch(EditorAction.SelectTextLayer(hit.id))
                                                editingLayerId = hit.id
                                            }
                                        }
                                    )
                                }
                                .pointerInput(boxWpx, boxHpx) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            if (event.type == PointerEventType.Scroll) {
                                                val deltaY = event.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                                                if (deltaY != 0f) {
                                                    val factor = if (deltaY < 0f) 1.07f else 0.93f
                                                    val selected = latestState.selectedLayer
                                                    if (selected != null && latestTab != DesktopInspectorTab.PHOTO) {
                                                        val newScale = (selected.scale * factor).coerceIn(0.35f, 4.5f)
                                                        onDispatch(
                                                            EditorAction.UpdateTextLayer(selected.id, recordUndo = true) {
                                                                it.copy(scale = newScale)
                                                            }
                                                        )
                                                    } else if (latestState.background is BackgroundSource.Photo) {
                                                        val photo = latestState.background as BackgroundSource.Photo
                                                        val pre = latestState
                                                        onDispatch(
                                                            EditorAction.UpdatePhotoTransformPreview(
                                                                scale = (photo.scale * factor).coerceIn(1f, 6f),
                                                                panX = photo.panX,
                                                                panY = photo.panY
                                                            )
                                                        )
                                                        onDispatch(EditorAction.CommitPhotoTransform(pre))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                .pointerInput(boxWpx, boxHpx) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        if (latestState.isEyedropperActive) return@awaitEachGesture
                                        val preGestureState = latestState
                                        val hit = findTopHitDesktop(
                                            down.position.x,
                                            down.position.y,
                                            preGestureState.textLayers,
                                            boxWpx,
                                            boxHpx,
                                            fontCache
                                        )
                                        val targetLayer = hit ?: if (latestTab != DesktopInspectorTab.PHOTO) {
                                            preGestureState.selectedLayer
                                        } else null

                                        if (targetLayer != null) {
                                            if (preGestureState.selectedLayerId != targetLayer.id) {
                                                onDispatch(EditorAction.SelectTextLayer(targetLayer.id))
                                            }
                                            var rawCx = targetLayer.centerX
                                            var rawCy = targetLayer.centerY
                                            var lastPos = down.position
                                            var currentGuides = SnapGuideState()
                                            var moved = false

                                            try {
                                                while (true) {
                                                    val event = awaitPointerEvent()
                                                    val active = event.changes.firstOrNull { it.pressed } ?: break
                                                    val dx = active.position.x - lastPos.x
                                                    val dy = active.position.y - lastPos.y
                                                    lastPos = active.position
                                                    if (dx != 0f || dy != 0f) {
                                                        moved = true
                                                        rawCx = (rawCx + dx / boxWpx).coerceIn(-0.48f, 0.48f)
                                                        rawCy = (rawCy + dy / boxHpx).coerceIn(-0.48f, 0.48f)
                                                        val snap = AlignmentSnapHelper.snap(
                                                            rawX = rawCx,
                                                            rawY = rawCy,
                                                            rawRotationDegrees = targetLayer.rotationDegrees,
                                                            previousGuides = currentGuides,
                                                            checkRotation = false
                                                        )
                                                        currentGuides = snap.guides
                                                        activeSnapGuides = snap.guides
                                                        onDispatch(
                                                            EditorAction.UpdateTextLayer(targetLayer.id, recordUndo = false) {
                                                                it.copy(centerX = snap.x, centerY = snap.y)
                                                            }
                                                        )
                                                        active.consume()
                                                    }
                                                }
                                            } finally {
                                                activeSnapGuides = null
                                            }
                                            if (moved) {
                                                onDispatch(EditorAction.CommitLayerGesture(preGestureState))
                                            }
                                        } else {
                                            val bgSnapshot = preGestureState.background as? BackgroundSource.Photo
                                                ?: return@awaitEachGesture
                                            var currentPanX = bgSnapshot.panX
                                            var currentPanY = bgSnapshot.panY
                                            var lastPos = down.position
                                            var moved = false

                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val active = event.changes.firstOrNull { it.pressed } ?: break
                                                val dx = active.position.x - lastPos.x
                                                val dy = active.position.y - lastPos.y
                                                lastPos = active.position
                                                if (dx != 0f || dy != 0f) {
                                                    moved = true
                                                    val img = latestPhoto
                                                    if (img != null) {
                                                        val m = PhotoCropMath.computePhotoMetrics(
                                                            img.width,
                                                            img.height,
                                                            boxWpx,
                                                            boxHpx,
                                                            bgSnapshot
                                                        )
                                                        if (m.excessX > 1f) {
                                                            currentPanX = (currentPanX + dx / m.excessX).coerceIn(-1f, 1f)
                                                        }
                                                        if (m.excessY > 1f) {
                                                            currentPanY = (currentPanY + dy / m.excessY).coerceIn(-1f, 1f)
                                                        }
                                                    }
                                                    onDispatch(
                                                        EditorAction.UpdatePhotoTransformPreview(
                                                            scale = bgSnapshot.scale,
                                                            panX = currentPanX,
                                                            panY = currentPanY
                                                        )
                                                    )
                                                    active.consume()
                                                }
                                            }
                                            if (moved) {
                                                onDispatch(EditorAction.CommitPhotoTransform(preGestureState))
                                            }
                                        }
                                    }
                                }
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawIntoCanvas { composeCanvas ->
                                    DesktopPostCraftRenderer.render(
                                        canvas = composeCanvas.nativeCanvas,
                                        widthPx = size.width.toInt(),
                                        heightPx = size.height.toInt(),
                                        state = state,
                                        photoImage = photoImage,
                                        fontCache = fontCache
                                    )
                                }

                                val selected = state.selectedLayer
                                if (selected != null && selected.text.isNotBlank()) {
                                    val bounds = DesktopPostCraftRenderer.measureLayerBounds(size.width, selected, fontCache)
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
                                DesktopSafeZoneOverlay()
                            }

                            activeSnapGuides?.let { guides ->
                                DesktopAlignmentGridOverlay(guides)
                            }

                            if (state.isEyedropperActive) {
                                DesktopEyedropperOverlay(
                                    state = state,
                                    photoImage = photoImage,
                                    fontCache = fontCache,
                                    canvasWidthPx = boxWpx.toInt(),
                                    canvasHeightPx = boxHpx.toInt(),
                                    onColorPicked = { pickedArgb ->
                                        state.selectedLayerId?.let { id ->
                                            onDispatch(EditorAction.ApplyLayerColor(id, pickedArgb))
                                        } ?: onDispatch(EditorAction.SetEyedropperActive(false))
                                    }
                                )
                            }
                        }
                    }

                    // Right Inspector Sidebar
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .width(370.dp)
                            .fillMaxHeight()
                            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline))
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            TabRow(selectedTabIndex = activeTab.ordinal) {
                                DesktopInspectorTab.entries.forEach { tab ->
                                    Tab(
                                        selected = activeTab == tab,
                                        onClick = {
                                            if (state.isEyedropperActive) {
                                                onDispatch(EditorAction.SetEyedropperActive(false))
                                            }
                                            activeTab = tab
                                        },
                                        icon = { Icon(tab.icon, contentDescription = tab.label, modifier = Modifier.size(18.dp)) },
                                        text = { Text(tab.label, fontSize = 11.sp, maxLines = 1) }
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                when (activeTab) {
                                    DesktopInspectorTab.PHOTO -> DesktopPhotoInspector(
                                        state = state,
                                        onPickPhoto = {
                                            DesktopMediaHelper.chooseImageFile()?.let { openPhotoFile(it) }
                                        },
                                        onDispatch = onDispatch
                                    )

                                    DesktopInspectorTab.OVERLAY -> DesktopOverlayInspector(
                                        state = state,
                                        onDispatch = onDispatch
                                    )

                                    DesktopInspectorTab.TEXT -> DesktopTextInspector(
                                        state = state,
                                        onEditSelectedText = { editingLayerId = state.selectedLayerId },
                                        onDispatch = onDispatch
                                    )

                                    DesktopInspectorTab.FONT -> DesktopFontInspector(
                                        selectedLayer = state.selectedLayer,
                                        fontCache = fontCache,
                                        onSelectFont = { spec ->
                                            state.selectedLayerId?.let { id ->
                                                onDispatch(
                                                    EditorAction.UpdateTextLayer(id, recordUndo = true) { layer ->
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

                                    DesktopInspectorTab.COLOR -> DesktopColorInspector(
                                        state = state,
                                        onDispatch = onDispatch
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val editingLayer = state.textLayers.firstOrNull { it.id == editingLayerId }
    if (editingLayer != null) {
        var textDraft by remember(editingLayer.id) { mutableStateOf(editingLayer.text) }
        AlertDialog(
            onDismissRequest = { editingLayerId = null },
            title = { Text("Edit text") },
            text = {
                OutlinedTextField(
                    value = textDraft,
                    onValueChange = { textDraft = it },
                    minLines = 3,
                    maxLines = 8,
                    modifier = Modifier.width(360.dp)
                )
            },
            confirmButton = {
                Button(onClick = {
                    onDispatch(
                        EditorAction.UpdateTextLayer(editingLayer.id, recordUndo = true) {
                            it.copy(text = textDraft)
                        }
                    )
                    editingLayerId = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingLayerId = null }) { Text("Cancel") }
            }
        )
    }

    if (showExportDialog) {
        DesktopExportDialog(
            aspectRatio = state.aspectRatio,
            onDismiss = { showExportDialog = false },
            onExport = { format, quality ->
                scope.launch {
                    val outFile = DesktopMediaHelper.buildExportFile(format)
                    val ok = withContext(Dispatchers.IO) {
                        DesktopMediaHelper.exportFullResolution(
                            state = state,
                            photoImage = photoImage,
                            fontCache = fontCache,
                            format = format,
                            jpegQuality = quality,
                            outputFile = outFile
                        )
                    }
                    showExportDialog = false
                    if (ok) {
                        snackbarHostState.showSnackbar("Saved: ${outFile.absolutePath}")
                    } else {
                        snackbarHostState.showSnackbar("Export failed.")
                    }
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DesktopPhotoInspector(
    state: EditorState,
    onPickPhoto: () -> Unit,
    onDispatch: (EditorAction) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(onClick = onPickPhoto, modifier = Modifier.weight(1f)) {
            Icon(Icons.Outlined.PhotoLibrary, null, Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Choose Photo")
        }
        if (state.background is BackgroundSource.Photo) {
            OutlinedButton(onClick = { onDispatch(EditorAction.ResetPhotoTransform) }) {
                Icon(Icons.Outlined.CenterFocusStrong, contentDescription = "Reset photo crop", Modifier.size(16.dp))
            }
        }
    }

    val photo = state.background as? BackgroundSource.Photo
    if (photo != null) {
        var preDrag by remember { mutableStateOf<EditorState?>(null) }
        Text("Photo zoom: ${String.format(Locale.US, "%.2fx", photo.scale)}", style = MaterialTheme.typography.labelMedium)
        Slider(
            value = photo.scale,
            onValueChange = { s ->
                if (preDrag == null) preDrag = state
                onDispatch(EditorAction.UpdatePhotoTransformPreview(s, photo.panX, photo.panY))
            },
            onValueChangeFinished = {
                preDrag?.let { onDispatch(EditorAction.CommitPhotoTransform(it)) }
                preDrag = null
            },
            valueRange = 1f..6f
        )
        Text("Tip: Drag a photo onto the window, pan with mouse drag, or zoom with scroll wheel.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Text("Gradient & solid backdrops", style = MaterialTheme.typography.labelMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SamplePresets.gradientPresets.forEach { (name, gradient) ->
            val selected = state.background == gradient
            Surface(
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                modifier = Modifier.clickable { onDispatch(EditorAction.SetBackground(gradient)) }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Brush.verticalGradient(listOf(Color(gradient.topColorArgb), Color(gradient.bottomColorArgb))))
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(name, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        SamplePresets.solidPresets.forEach { colorArgb ->
            val solid = BackgroundSource.SolidColor(colorArgb)
            val selected = state.background == solid
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(colorArgb))
                    .border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                    .clickable { onDispatch(EditorAction.SetBackground(solid)) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DesktopOverlayInspector(
    state: EditorState,
    onDispatch: (EditorAction) -> Unit
) {
    val overlay = state.overlay
    var preDrag by remember { mutableStateOf<EditorState?>(null) }
    var showCustomPicker by remember { mutableStateOf(false) }

    val modes = listOf(
        OverlayMode.NONE to "None",
        OverlayMode.BLACK to "Black",
        OverlayMode.WHITE to "White",
        OverlayMode.COLOR to "Color"
    )
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        modes.forEachIndexed { index, (mode, label) ->
            SegmentedButton(
                selected = overlay.mode == mode,
                onClick = { onDispatch(EditorAction.SetOverlayMode(mode)) },
                shape = SegmentedButtonDefaults.itemShape(index, modes.size)
            ) {
                Text(label, maxLines = 1)
            }
        }
    }

    Text("Tint color", style = MaterialTheme.typography.labelMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                .clickable { showCustomPicker = true }
        ) {
            Icon(Icons.Outlined.Tune, contentDescription = "Custom overlay color", modifier = Modifier.size(16.dp))
        }
        ColorUtils.overlaySwatches.forEach { argb ->
            val selected = overlay.mode == OverlayMode.COLOR && overlay.colorArgb == argb
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(argb))
                    .border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                    .clickable { onDispatch(EditorAction.SetOverlayColor(argb)) }
            )
        }
    }

    val enabled = overlay.mode != OverlayMode.NONE
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Opacity", style = MaterialTheme.typography.bodyMedium)
        Text("${(overlay.opacity * 100f).roundToInt()}%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
    Slider(
        value = overlay.opacity,
        enabled = enabled,
        onValueChange = { v ->
            if (preDrag == null) preDrag = state
            onDispatch(EditorAction.SetOverlayOpacityPreview(v))
        },
        onValueChangeFinished = {
            preDrag?.let { onDispatch(EditorAction.CommitOverlayOpacity(it)) }
            preDrag = null
        },
        valueRange = 0f..1f
    )

    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Top-to-bottom fade", style = MaterialTheme.typography.bodyMedium)
        Switch(
            checked = overlay.isGradientFade,
            enabled = enabled,
            onCheckedChange = { onDispatch(EditorAction.SetOverlayGradientFade(it)) }
        )
    }

    if (showCustomPicker) {
        DesktopHsvColorPickerDialog(
            title = "Custom overlay color",
            initialColorArgb = overlay.colorArgb,
            onDismiss = { showCustomPicker = false },
            onConfirmColor = { chosen ->
                showCustomPicker = false
                onDispatch(EditorAction.SetOverlayColor(chosen))
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DesktopTextInspector(
    state: EditorState,
    onEditSelectedText: () -> Unit,
    onDispatch: (EditorAction) -> Unit
) {
    val selected = state.selectedLayer
    var preDrag by remember { mutableStateOf<EditorState?>(null) }

    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        Button(onClick = { onDispatch(EditorAction.AddTextLayer("\"YOUR QUOTE HERE\"")) }) {
            Icon(Icons.Outlined.Add, null, Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Add text")
        }
        if (selected != null) {
            FilledTonalButton(onClick = onEditSelectedText, modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.Edit, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Edit")
            }
            IconButton(onClick = { onDispatch(EditorAction.DuplicateTextLayer(selected.id)) }) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = "Duplicate")
            }
            if (state.textLayers.size > 1 && state.textLayers.lastOrNull()?.id != selected.id) {
                IconButton(onClick = { onDispatch(EditorAction.BringLayerToFront(selected.id)) }) {
                    Icon(Icons.Outlined.FlipToFront, contentDescription = "Bring to front")
                }
            }
            IconButton(onClick = { onDispatch(EditorAction.DeleteTextLayer(selected.id)) }) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (state.textLayers.isNotEmpty()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            state.textLayers.forEachIndexed { idx, layer ->
                FilterChip(
                    selected = layer.id == selected?.id,
                    onClick = { onDispatch(EditorAction.SelectTextLayer(layer.id)) },
                    label = {
                        Text(
                            "${idx + 1}. ${layer.text.replace('\n', ' ')}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(120.dp)
                        )
                    }
                )
            }
        }
    }

    if (selected == null) {
        Text("Click Add text to add a quote or caption layer.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val aligns = listOf(
                TextAlignOption.LEFT to Icons.AutoMirrored.Outlined.FormatAlignLeft,
                TextAlignOption.CENTER to Icons.Outlined.FormatAlignCenter,
                TextAlignOption.RIGHT to Icons.AutoMirrored.Outlined.FormatAlignRight
            )
            aligns.forEach { (opt, icon) ->
                FilterChip(
                    selected = selected.alignment == opt,
                    onClick = { onDispatch(EditorAction.UpdateTextLayer(selected.id, true) { it.copy(alignment = opt) }) },
                    label = { Icon(icon, contentDescription = opt.name, modifier = Modifier.size(16.dp)) }
                )
            }
        }
        FilterChip(
            selected = selected.uppercase,
            onClick = { onDispatch(EditorAction.UpdateTextLayer(selected.id, true) { it.copy(uppercase = !it.uppercase) }) },
            label = { Text("AA") }
        )
    }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(
            TextEffect.NONE to "Plain",
            TextEffect.SHADOW to "Shadow",
            TextEffect.OUTLINE to "Outline",
            TextEffect.HIGHLIGHT_PILL to "Highlight",
            TextEffect.NEON_GLOW to "Neon"
        ).forEach { (effect, label) ->
            FilterChip(
                selected = selected.effect == effect,
                onClick = { onDispatch(EditorAction.UpdateTextLayer(selected.id, true) { it.copy(effect = effect) }) },
                label = { Text(label) }
            )
        }
    }

    fun updateSlider(transform: (TextLayer) -> TextLayer) {
        if (preDrag == null) preDrag = state
        onDispatch(EditorAction.UpdateTextLayer(selected.id, recordUndo = false, transform = transform))
    }

    fun commitSlider() {
        preDrag?.let { onDispatch(EditorAction.CommitLayerGesture(it)) }
        preDrag = null
    }

    InspectorSlider("Size", "${selected.fontSizeRefPx.roundToInt()}", selected.fontSizeRefPx, 24f..140f, { v -> updateSlider { it.copy(fontSizeRefPx = v) } }, ::commitSlider)
    InspectorSlider("Scale", String.format(Locale.US, "%.2fx", selected.scale), selected.scale, 0.35f..3.5f, { v -> updateSlider { it.copy(scale = v) } }, ::commitSlider)
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Rotation: ${selected.rotationDegrees.roundToInt()}°", style = MaterialTheme.typography.labelMedium)
        TextButton(onClick = { onDispatch(EditorAction.UpdateTextLayer(selected.id, true) { it.copy(rotationDegrees = 0f) }) }) {
            Text("Reset 0°")
        }
    }
    Slider(
        value = selected.rotationDegrees.coerceIn(-180f, 180f),
        onValueChange = { r -> updateSlider { it.copy(rotationDegrees = r) } },
        onValueChangeFinished = ::commitSlider,
        valueRange = -180f..180f
    )
    InspectorSlider("Letter spacing", String.format(Locale.US, "%.2f", selected.letterSpacingEm), selected.letterSpacingEm, -0.04f..0.45f, { v -> updateSlider { it.copy(letterSpacingEm = v) } }, ::commitSlider)
    InspectorSlider("Line height", String.format(Locale.US, "%.2fx", selected.lineHeightMultiplier), selected.lineHeightMultiplier, 0.9f..2.0f, { v -> updateSlider { it.copy(lineHeightMultiplier = v) } }, ::commitSlider)
    InspectorSlider("Opacity", "${(selected.opacity * 100f).roundToInt()}%", selected.opacity, 0.1f..1f, { v -> updateSlider { it.copy(opacity = v) } }, ::commitSlider)
}

@Composable
private fun InspectorSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onFinished: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            onValueChangeFinished = onFinished,
            valueRange = range
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DesktopFontInspector(
    selectedLayer: TextLayer?,
    fontCache: DesktopFontCache,
    onSelectFont: (com.postcraft.app.domain.SharedFontSpec) -> Unit
) {
    if (selectedLayer == null) {
        Text("Select or add a text layer to pick a font.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    val current = SharedFontCatalog.findById(selectedLayer.fontId)
    Text("Active: ${current.familyDisplayName} (${current.licenseName})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SharedFontCatalog.entries.forEach { spec ->
            val selected = spec.id == selectedLayer.fontId
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                modifier = Modifier.clickable { onSelectFont(spec) }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(96.dp).padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "Aa",
                        fontFamily = fontCache.resolveComposeFontFamily(spec.id),
                        fontWeight = FontWeight(spec.targetWeight),
                        fontStyle = if (spec.isItalic) FontStyle.Italic else FontStyle.Normal,
                        fontSize = 22.sp
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = spec.stripLabel,
                        fontFamily = fontCache.resolveComposeFontFamily(spec.id),
                        fontWeight = FontWeight(spec.targetWeight),
                        fontStyle = if (spec.isItalic) FontStyle.Italic else FontStyle.Normal,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DesktopColorInspector(
    state: EditorState,
    onDispatch: (EditorAction) -> Unit
) {
    val selected = state.selectedLayer
    if (selected == null) {
        Text("Select or add a text layer to change color.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    var showHsv by remember { mutableStateOf(false) }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        FilledTonalButton(
            onClick = { onDispatch(EditorAction.SetEyedropperActive(!state.isEyedropperActive)) },
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Outlined.Colorize, null, Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (state.isEyedropperActive) "Click Canvas…" else "Eyedropper")
        }
        OutlinedButton(onClick = { showHsv = true }, modifier = Modifier.weight(1f)) {
            Icon(Icons.Outlined.Tune, null, Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("HSV / Hex")
        }
    }

    Text("Swatches", style = MaterialTheme.typography.labelMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ColorUtils.quickSwatches.forEach { argb ->
            val active = selected.colorArgb == argb
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(argb))
                    .border(if (active) 3.dp else 1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                    .clickable { onDispatch(EditorAction.ApplyLayerColor(selected.id, argb)) }
            )
        }
    }

    if (state.recentColors.isNotEmpty()) {
        Text("Recently used", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.recentColors.forEach { argb ->
                val active = selected.colorArgb == argb
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(if (active) 3.dp else 1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                        .clickable { onDispatch(EditorAction.ApplyLayerColor(selected.id, argb)) }
                )
            }
        }
    }

    if (showHsv) {
        DesktopHsvColorPickerDialog(
            title = "Custom text color",
            initialColorArgb = selected.colorArgb,
            onDismiss = { showHsv = false },
            onConfirmColor = { chosen ->
                showHsv = false
                onDispatch(EditorAction.ApplyLayerColor(selected.id, chosen))
            }
        )
    }
}

@Composable
private fun DesktopSafeZoneOverlay() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val topH = size.height * 0.13f
        val botH = size.height * 0.18f
        val side = size.width * 0.06f
        val shade = Color(0x55E53935)
        drawRect(shade, Offset.Zero, Size(size.width, topH))
        drawRect(shade, Offset(0f, size.height - botH), Size(size.width, botH))
        drawRect(
            color = Color(0xCCFFFFFF),
            topLeft = Offset(side, topH),
            size = Size(size.width - side * 2f, size.height - topH - botH),
            style = Stroke(2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f))
        )
    }
}

@Composable
private fun DesktopAlignmentGridOverlay(guides: SnapGuideState) {
    val active = Color(0xFF38BDF8)
    val subtle = Color.White.copy(alpha = 0.24f)
    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
    Canvas(modifier = Modifier.fillMaxSize()) {
        listOf(size.width / 3f, size.width * 2f / 3f).forEach { x ->
            drawLine(subtle, Offset(x, 0f), Offset(x, size.height), 1.5f, pathEffect = dash)
        }
        listOf(size.height / 3f, size.height * 2f / 3f).forEach { y ->
            drawLine(subtle, Offset(0f, y), Offset(size.width, y), 1.5f, pathEffect = dash)
        }
        val sx = guides.snappedX
        AlignmentSnapHelper.xTargets.forEach { normX ->
            val snapped = sx != null && abs(sx - normX) < 0.001f
            val x = size.width * (0.5f + normX)
            drawLine(if (snapped) active else subtle, Offset(x, 0f), Offset(x, size.height), if (snapped) 3f else 1.5f, pathEffect = if (snapped) null else dash)
        }
        val sy = guides.snappedY
        AlignmentSnapHelper.yTargets.forEach { normY ->
            val snapped = sy != null && abs(sy - normY) < 0.001f
            val y = size.height * (0.5f + normY)
            drawLine(if (snapped) active else subtle, Offset(0f, y), Offset(size.width, y), if (snapped) 3f else 1.5f, pathEffect = if (snapped) null else dash)
        }
    }
}

@Composable
private fun DesktopEyedropperOverlay(
    state: EditorState,
    photoImage: Image?,
    fontCache: DesktopFontCache,
    canvasWidthPx: Int,
    canvasHeightPx: Int,
    onColorPicked: (Int) -> Unit
) {
    val sampledBitmap = remember(state.background, state.overlay, photoImage, canvasWidthPx, canvasHeightPx) {
        val w = canvasWidthPx.coerceAtLeast(1)
        val h = canvasHeightPx.coerceAtLeast(1)
        val surface = SkiaSurface.makeRasterN32Premul(w, h)
        surface.use { s ->
            DesktopPostCraftRenderer.render(s.canvas, w, h, state.copy(textLayers = emptyList()), photoImage, fontCache)
            val snap = s.makeImageSnapshot()
            val bmp = org.jetbrains.skia.Bitmap()
            bmp.allocN32Pixels(w, h)
            snap.readPixels(bmp, 0, 0)
            snap.close()
            bmp
        }
    }

    var cursor by remember { mutableStateOf<Offset?>(null) }
    var colorArgb by remember { mutableIntStateOf(0xFFFFFFFF.toInt()) }

    fun sampleAt(pos: Offset) {
        val x = pos.x.roundToInt().coerceIn(0, sampledBitmap.width - 1)
        val y = pos.y.roundToInt().coerceIn(0, sampledBitmap.height - 1)
        colorArgb = sampledBitmap.getColor(x, y)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(sampledBitmap) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val pos = event.changes.firstOrNull()?.position ?: continue
                        cursor = pos
                        sampleAt(pos)
                        if (event.type == PointerEventType.Press) {
                            event.changes.forEach { it.consume() }
                            onColorPicked(colorArgb)
                            break
                        }
                    }
                }
            }
    ) {
        val p = cursor
        if (p != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 6.dp,
                modifier = Modifier.offset {
                    IntOffset((p.x + 16f).roundToInt(), (p.y - 36f).roundToInt().coerceAtLeast(8))
                }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Box(Modifier.size(18.dp).clip(CircleShape).background(Color(colorArgb)).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape))
                    Spacer(Modifier.width(6.dp))
                    Text(ColorUtils.formatHex(colorArgb), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun DesktopExportDialog(
    aspectRatio: AspectRatioPreset,
    onDismiss: () -> Unit,
    onExport: (DesktopExportFormat, Int) -> Unit
) {
    var format by remember { mutableStateOf(DesktopExportFormat.JPEG) }
    var quality by remember { mutableIntStateOf(92) }
    val outDir = remember { DesktopMediaHelper.defaultExportDirectory() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export image (${aspectRatio.exportWidth}×${aspectRatio.exportHeight})") },
        text = {
            Column(modifier = Modifier.width(340.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    DesktopExportFormat.entries.forEachIndexed { idx, fmt ->
                        SegmentedButton(
                            selected = format == fmt,
                            onClick = { format = fmt },
                            shape = SegmentedButtonDefaults.itemShape(idx, DesktopExportFormat.entries.size)
                        ) { Text(fmt.label) }
                    }
                }
                if (format == DesktopExportFormat.JPEG) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("JPEG quality")
                        Text("$quality%", color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(value = quality.toFloat(), onValueChange = { quality = it.roundToInt() }, valueRange = 60f..100f)
                }
                Text("Saves to: ${outDir.absolutePath}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = { DesktopMediaHelper.openFolderInExplorer(outDir) }) {
                    Icon(Icons.Outlined.FolderOpen, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Export Folder")
                }
            }
        },
        confirmButton = {
            Button(onClick = { onExport(format, quality) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun findTopHitDesktop(
    px: Float,
    py: Float,
    layers: List<TextLayer>,
    canvasWidth: Float,
    canvasHeight: Float,
    fontCache: DesktopFontCache
): TextLayer? {
    for (layer in layers.asReversed()) {
        val bounds = DesktopPostCraftRenderer.measureLayerBounds(canvasWidth, layer, fontCache)
        if (PhotoCropMath.hitTestLayer(px, py, layer, canvasWidth, canvasHeight, bounds.widthPx + 32f, bounds.heightPx + 32f)) {
            return layer
        }
    }
    return null
}
