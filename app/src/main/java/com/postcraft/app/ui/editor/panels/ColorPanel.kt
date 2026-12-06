package com.postcraft.app.ui.editor.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Colorize
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.postcraft.app.domain.TextLayer
import com.postcraft.app.ui.components.HsvColorPickerDialog
import com.postcraft.app.util.ColorUtils

@Composable
fun ColorPanel(
    selectedLayer: TextLayer?,
    recentColors: List<Int>,
    isEyedropperActive: Boolean,
    onSelectColor: (Int) -> Unit,
    onToggleEyedropper: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var showHsvDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (selectedLayer == null) {
            Text(
                text = stringResource(R.string.color_select_layer_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@Column
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = { onToggleEyedropper(!isEyedropperActive) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Colorize,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isEyedropperActive) {
                        stringResource(R.string.color_eyedropper_active)
                    } else {
                        stringResource(R.string.color_eyedropper)
                    },
                    maxLines = 1
                )
            }

            OutlinedButton(
                onClick = { showHsvDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.color_custom_hsv), maxLines = 1)
            }
        }

        // Quick swatches
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(end = 8.dp)
        ) {
            items(ColorUtils.quickSwatches) { colorArgb ->
                ColorSwatchCircle(
                    colorArgb = colorArgb,
                    selected = selectedLayer.colorArgb == colorArgb,
                    onClick = { onSelectColor(colorArgb) }
                )
            }
        }

        if (recentColors.isNotEmpty()) {
            Text(
                text = stringResource(R.string.color_recent_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(end = 8.dp)
            ) {
                items(recentColors) { colorArgb ->
                    ColorSwatchCircle(
                        colorArgb = colorArgb,
                        selected = selectedLayer.colorArgb == colorArgb,
                        onClick = { onSelectColor(colorArgb) }
                    )
                }
            }
        }
    }

    if (showHsvDialog && selectedLayer != null) {
        HsvColorPickerDialog(
            initialColorArgb = selectedLayer.colorArgb,
            onDismiss = { showHsvDialog = false },
            onConfirmColor = { chosen ->
                showHsvDialog = false
                onSelectColor(chosen)
            }
        )
    }
}

@Composable
private fun ColorSwatchCircle(
    colorArgb: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val hexCd = stringResource(R.string.cd_color_swatch, ColorUtils.formatHex(colorArgb))
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color(colorArgb))
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outline
                },
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .semantics { contentDescription = hexCd }
    )
}
