package com.postcraft.app.ui.editor.panels

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.postcraft.app.R
import com.postcraft.app.data.ExportFormat
import com.postcraft.app.data.ExportOptions
import com.postcraft.app.domain.AspectRatioPreset
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSheet(
    aspectRatio: AspectRatioPreset,
    isExporting: Boolean,
    onDismiss: () -> Unit,
    onSaveToGallery: (ExportOptions) -> Unit,
    onShare: (ExportOptions) -> Unit
) {
    var format by remember { mutableStateOf(ExportFormat.JPEG) }
    var jpegQuality by remember { mutableIntStateOf(92) }
    val options = ExportOptions(format = format, jpegQuality = jpegQuality)

    ModalBottomSheet(onDismissRequest = { if (!isExporting) onDismiss() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column {
                Text(
                    text = stringResource(R.string.export_sheet_title),
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = stringResource(
                        R.string.export_resolution_summary,
                        aspectRatio.exportWidth,
                        aspectRatio.exportHeight,
                        aspectRatio.shortLabel
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ExportFormat.entries.forEachIndexed { index, item ->
                    SegmentedButton(
                        selected = format == item,
                        onClick = { format = item },
                        enabled = !isExporting,
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = ExportFormat.entries.size
                        )
                    ) {
                        Text(text = item.label)
                    }
                }
            }

            if (format == ExportFormat.JPEG) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.export_quality_label),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "$jpegQuality%",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = jpegQuality.toFloat(),
                        enabled = !isExporting,
                        onValueChange = { jpegQuality = it.roundToInt() },
                        valueRange = 60f..100f
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { onSaveToGallery(options) },
                    enabled = !isExporting,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.export_save_gallery))
                }

                FilledTonalButton(
                    onClick = { onShare(options) },
                    enabled = !isExporting,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.export_share))
                }
            }
        }
    }
}
