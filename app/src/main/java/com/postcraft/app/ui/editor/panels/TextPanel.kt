package com.postcraft.app.ui.editor.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.FormatAlignRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FlipToFront
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.postcraft.app.R
import com.postcraft.app.domain.EditorState
import com.postcraft.app.domain.TextAlignOption
import com.postcraft.app.domain.TextEffect
import com.postcraft.app.domain.TextLayer
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun TextPanel(
    state: EditorState,
    layers: List<TextLayer>,
    selectedLayer: TextLayer?,
    onAddLayer: () -> Unit,
    onSelectLayer: (String) -> Unit,
    onEditSelectedText: () -> Unit,
    onDuplicateSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onBringSelectedToFront: () -> Unit,
    onUpdateSelected: (recordUndo: Boolean, (TextLayer) -> TextLayer) -> Unit,
    onCommitSliderSnapshot: (EditorState) -> Unit,
    modifier: Modifier = Modifier
) {
    var preDragSnapshot by remember { mutableStateOf<EditorState?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 240.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onAddLayer,
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = stringResource(R.string.text_add_layer))
            }

            if (selectedLayer != null) {
                FilledTonalButton(
                    onClick = onEditSelectedText,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = stringResource(R.string.text_edit_button), maxLines = 1)
                }

                IconButton(onClick = onDuplicateSelected) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = stringResource(R.string.cd_duplicate_layer)
                    )
                }
                if (layers.size > 1 && layers.lastOrNull()?.id != selectedLayer.id) {
                    IconButton(onClick = onBringSelectedToFront) {
                        Icon(
                            imageVector = Icons.Outlined.FlipToFront,
                            contentDescription = stringResource(R.string.cd_bring_front)
                        )
                    }
                }
                IconButton(onClick = onDeleteSelected) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_layer),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        if (layers.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 8.dp)
            ) {
                itemsIndexed(layers, key = { _, item -> item.id }) { index, layer ->
                    val isSelected = layer.id == selectedLayer?.id
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.clickable { onSelectLayer(layer.id) }
                    ) {
                        Text(
                            text = "${index + 1}. ${layer.text.replace('\n', ' ')}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .width(120.dp)
                        )
                    }
                }
            }
        }

        if (selectedLayer == null) {
            Text(
                text = stringResource(R.string.text_empty_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@Column
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val alignments = listOf(
                    TextAlignOption.LEFT to Triple(
                        Icons.AutoMirrored.Outlined.FormatAlignLeft,
                        R.string.cd_align_left,
                        selectedLayer.alignment == TextAlignOption.LEFT
                    ),
                    TextAlignOption.CENTER to Triple(
                        Icons.Outlined.FormatAlignCenter,
                        R.string.cd_align_center,
                        selectedLayer.alignment == TextAlignOption.CENTER
                    ),
                    TextAlignOption.RIGHT to Triple(
                        Icons.AutoMirrored.Outlined.FormatAlignRight,
                        R.string.cd_align_right,
                        selectedLayer.alignment == TextAlignOption.RIGHT
                    )
                )
                alignments.forEach { (option, triple) ->
                    val (icon, cdRes, active) = triple
                    FilterChip(
                        selected = active,
                        onClick = { onUpdateSelected(true) { it.copy(alignment = option) } },
                        label = {
                            Icon(
                                imageVector = icon,
                                contentDescription = stringResource(cdRes),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }
            }

            FilterChip(
                selected = selectedLayer.uppercase,
                onClick = { onUpdateSelected(true) { it.copy(uppercase = !it.uppercase) } },
                label = { Text(text = stringResource(R.string.text_uppercase_toggle)) }
            )
        }

        // Text effects row
        val effectOptions = listOf(
            TextEffect.NONE to R.string.effect_none,
            TextEffect.SHADOW to R.string.effect_shadow,
            TextEffect.OUTLINE to R.string.effect_outline,
            TextEffect.HIGHLIGHT_PILL to R.string.effect_pill,
            TextEffect.NEON_GLOW to R.string.effect_neon
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(end = 8.dp)
        ) {
            itemsIndexed(effectOptions) { _, (effect, labelRes) ->
                FilterChip(
                    selected = selectedLayer.effect == effect,
                    onClick = { onUpdateSelected(true) { it.copy(effect = effect) } },
                    label = { Text(text = stringResource(labelRes)) }
                )
            }
        }

        fun beginSliderDrag() {
            if (preDragSnapshot == null) preDragSnapshot = state
        }

        fun finishSliderDrag() {
            val snapshot = preDragSnapshot
            preDragSnapshot = null
            if (snapshot != null) onCommitSliderSnapshot(snapshot)
        }

        CompactSliderRow(
            label = stringResource(R.string.text_size_label),
            valueText = "${selectedLayer.fontSizeRefPx.roundToInt()}",
            value = selectedLayer.fontSizeRefPx,
            range = 24f..140f,
            onValueChange = { size ->
                beginSliderDrag()
                onUpdateSelected(false) { it.copy(fontSizeRefPx = size) }
            },
            onValueChangeFinished = ::finishSliderDrag
        )
        CompactSliderRow(
            label = stringResource(R.string.text_letter_spacing_label),
            valueText = String.format(Locale.US, "%.2f", selectedLayer.letterSpacingEm),
            value = selectedLayer.letterSpacingEm,
            range = -0.04f..0.45f,
            onValueChange = { ls ->
                beginSliderDrag()
                onUpdateSelected(false) { it.copy(letterSpacingEm = ls) }
            },
            onValueChangeFinished = ::finishSliderDrag
        )
        CompactSliderRow(
            label = stringResource(R.string.text_line_height_label),
            valueText = String.format(Locale.US, "%.2fx", selectedLayer.lineHeightMultiplier),
            value = selectedLayer.lineHeightMultiplier,
            range = 0.9f..2.0f,
            onValueChange = { lh ->
                beginSliderDrag()
                onUpdateSelected(false) { it.copy(lineHeightMultiplier = lh) }
            },
            onValueChangeFinished = ::finishSliderDrag
        )
        CompactSliderRow(
            label = stringResource(R.string.text_opacity_label),
            valueText = "${(selectedLayer.opacity * 100f).roundToInt()}%",
            value = selectedLayer.opacity,
            range = 0.1f..1f,
            onValueChange = { alpha ->
                beginSliderDrag()
                onUpdateSelected(false) { it.copy(opacity = alpha) }
            },
            onValueChangeFinished = ::finishSliderDrag
        )
    }
}

@Composable
private fun CompactSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.labelMedium)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = range,
            modifier = Modifier.height(32.dp)
        )
    }
}
