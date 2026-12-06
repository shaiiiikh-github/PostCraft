package com.postcraft.app.ui.editor.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.postcraft.app.R
import com.postcraft.app.domain.EditorState
import com.postcraft.app.domain.OverlayConfig
import com.postcraft.app.domain.OverlayMode
import com.postcraft.app.ui.components.HsvColorPickerDialog
import com.postcraft.app.util.ColorUtils
import kotlin.math.roundToInt

@Composable
fun OverlayPanel(
    state: EditorState,
    overlay: OverlayConfig,
    onSelectMode: (OverlayMode) -> Unit,
    onSelectColor: (Int) -> Unit,
    onOpacityPreview: (Float) -> Unit,
    onOpacityCommit: (EditorState) -> Unit,
    onToggleGradientFade: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var preDragSnapshot by remember { mutableStateOf<EditorState?>(null) }
    var showColorDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 250.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val modes = listOf(
            OverlayMode.NONE to stringResource(R.string.overlay_mode_none),
            OverlayMode.BLACK to stringResource(R.string.overlay_mode_black),
            OverlayMode.WHITE to stringResource(R.string.overlay_mode_white),
            OverlayMode.COLOR to stringResource(R.string.overlay_mode_color)
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            modes.forEachIndexed { index, (mode, label) ->
                SegmentedButton(
                    selected = overlay.mode == mode,
                    onClick = { onSelectMode(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size)
                ) {
                    Text(text = label, maxLines = 1)
                }
            }
        }

        // Color swatches & custom HSV/Hex picker for multi-color overlays
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.overlay_color_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (overlay.mode == OverlayMode.COLOR) {
                Text(
                    text = ColorUtils.formatHex(overlay.colorArgb),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            contentPadding = PaddingValues(end = 8.dp)
        ) {
            item {
                val customCd = stringResource(R.string.cd_overlay_custom_color)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        .clickable { showColorDialog = true }
                        .semantics { contentDescription = customCd }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            items(ColorUtils.overlaySwatches) { colorArgb ->
                val isSelected = overlay.mode == OverlayMode.COLOR && overlay.colorArgb == colorArgb
                val swatchCd = stringResource(R.string.cd_color_swatch, ColorUtils.formatHex(colorArgb))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(colorArgb))
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline
                            },
                            shape = CircleShape
                        )
                        .clickable { onSelectColor(colorArgb) }
                        .semantics { contentDescription = swatchCd }
                )
            }
        }

        val sliderEnabled = overlay.mode != OverlayMode.NONE
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.overlay_opacity_label),
                style = MaterialTheme.typography.bodyMedium,
                color = if (sliderEnabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Text(
                text = "${(overlay.opacity * 100f).roundToInt()}%",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Slider(
            value = overlay.opacity,
            enabled = sliderEnabled,
            onValueChange = { newValue ->
                if (preDragSnapshot == null) {
                    preDragSnapshot = state
                }
                onOpacityPreview(newValue)
            },
            onValueChangeFinished = {
                val snapshot = preDragSnapshot
                preDragSnapshot = null
                if (snapshot != null) {
                    onOpacityCommit(snapshot)
                }
            },
            valueRange = 0f..1f
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.overlay_gradient_fade),
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = stringResource(R.string.overlay_gradient_fade_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = overlay.isGradientFade,
                enabled = sliderEnabled,
                onCheckedChange = onToggleGradientFade
            )
        }
    }

    if (showColorDialog) {
        HsvColorPickerDialog(
            initialColorArgb = overlay.colorArgb,
            titleRes = R.string.overlay_picker_title,
            onDismiss = { showColorDialog = false },
            onConfirmColor = { chosen ->
                showColorDialog = false
                onSelectColor(chosen)
            }
        )
    }
}
