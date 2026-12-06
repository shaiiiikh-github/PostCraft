package com.postcraft.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Draws non-exported Instagram Story/Reel safe-zone margins over the preview canvas.
 * Top ~13% and bottom ~18% are typically obscured by Instagram profile, header, and reply UI.
 */
@Composable
fun SafeZoneGuideOverlay(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val topUnsafeH = size.height * 0.13f
        val bottomUnsafeH = size.height * 0.18f
        val sideMargin = size.width * 0.06f
        val dangerShade = Color(0x55E53935)
        val guideStroke = Color(0xCCFFFFFF)
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)

        // Top UI unsafe band
        drawRect(
            color = dangerShade,
            topLeft = Offset.Zero,
            size = Size(size.width, topUnsafeH)
        )
        // Bottom UI unsafe band
        drawRect(
            color = dangerShade,
            topLeft = Offset(0f, size.height - bottomUnsafeH),
            size = Size(size.width, bottomUnsafeH)
        )
        // Inner safe frame dashed border
        drawRect(
            color = guideStroke,
            topLeft = Offset(sideMargin, topUnsafeH),
            size = Size(
                size.width - sideMargin * 2f,
                size.height - topUnsafeH - bottomUnsafeH
            ),
            style = Stroke(width = 2f, pathEffect = dashEffect)
        )
    }
}
