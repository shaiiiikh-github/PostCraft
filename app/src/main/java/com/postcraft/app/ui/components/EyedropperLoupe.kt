package com.postcraft.app.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import com.postcraft.app.R
import com.postcraft.app.data.PostCraftRenderer
import com.postcraft.app.domain.EditorState
import com.postcraft.app.util.ColorUtils
import kotlin.math.roundToInt

/**
 * Interactive pixel sampler that renders a lightweight backdrop+overlay snapshot at the preview
 * size and samples the color directly under the user's finger.
 */
@Composable
fun EyedropperOverlay(
    state: EditorState,
    photoBitmap: Bitmap?,
    canvasWidthPx: Int,
    canvasHeightPx: Int,
    onColorPicked: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val sampleBitmap = remember(state.background, state.overlay, photoBitmap, canvasWidthPx, canvasHeightPx) {
        val w = canvasWidthPx.coerceAtLeast(1)
        val h = canvasHeightPx.coerceAtLeast(1)
        createBitmap(w, h).also { bmp ->
            val backdropOnly = state.copy(textLayers = emptyList())
            PostCraftRenderer.render(
                canvas = AndroidCanvas(bmp),
                widthPx = w,
                heightPx = h,
                state = backdropOnly,
                photoBitmap = photoBitmap
            )
        }
    }

    DisposableEffect(sampleBitmap) {
        onDispose {
            if (!sampleBitmap.isRecycled) sampleBitmap.recycle()
        }
    }

    var touchOffset by remember { mutableStateOf<Offset?>(null) }
    var sampledColor by remember { mutableIntStateOf(0xFFFFFFFF.toInt()) }

    fun sampleAt(offset: Offset) {
        val x = offset.x.roundToInt().coerceIn(0, sampleBitmap.width - 1)
        val y = offset.y.roundToInt().coerceIn(0, sampleBitmap.height - 1)
        sampledColor = sampleBitmap[x, y]
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(sampleBitmap) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    touchOffset = down.position
                    sampleAt(down.position)
                    while (true) {
                        val event = awaitPointerEvent()
                        val active = event.changes.firstOrNull { it.pressed }
                        if (active == null) {
                            onColorPicked(sampledColor)
                            break
                        }
                        active.consume()
                        touchOffset = active.position
                        sampleAt(active.position)
                    }
                }
            }
    ) {
        Surface(
            color = Color.Black.copy(alpha = 0.72f),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp)
        ) {
            Text(
                text = stringResource(R.string.eyedropper_hint),
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }

        val pos = touchOffset
        if (pos != null) {
            val density = LocalDensity.current
            val yShiftPx = with(density) { 56.dp.toPx() }
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
                modifier = Modifier.offset {
                    IntOffset(
                        x = (pos.x - 60f).roundToInt().coerceIn(0, (canvasWidthPx - 140).coerceAtLeast(0)),
                        y = (pos.y - yShiftPx).roundToInt().coerceAtLeast(8)
                    )
                }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color(sampledColor))
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = ColorUtils.formatHex(sampledColor),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}
