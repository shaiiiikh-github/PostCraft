package com.postcraft.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.unit.dp
import com.postcraft.app.util.AlignmentSnapHelper
import com.postcraft.app.util.SnapGuideState
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Instagram Stories-style alignment grid and active snap lines shown only while dragging
 * or rotating a text layer (excluded from final exports).
 */
@Composable
fun AlignmentGridOverlay(
    guides: SnapGuideState,
    modifier: Modifier = Modifier
) {
    val activeSnapColor = Color(0xFF38BDF8)
    val subtleGridColor = Color.White.copy(alpha = 0.24f)
    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle rule-of-thirds & margin reference grid while dragging
            val thirdX1 = size.width / 3f
            val thirdX2 = size.width * 2f / 3f
            val thirdY1 = size.height / 3f
            val thirdY2 = size.height * 2f / 3f

            listOf(thirdX1, thirdX2).forEach { x ->
                drawLine(
                    color = subtleGridColor,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1.5f,
                    pathEffect = dashEffect
                )
            }
            listOf(thirdY1, thirdY2).forEach { y ->
                drawLine(
                    color = subtleGridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.5f,
                    pathEffect = dashEffect
                )
            }

            // Margin & center alignment guides
            val snappedX = guides.snappedX
            AlignmentSnapHelper.xTargets.forEach { normX ->
                val isSnapped = snappedX != null && abs(snappedX - normX) < 0.001f
                val x = size.width * (0.5f + normX)
                drawLine(
                    color = if (isSnapped) activeSnapColor else subtleGridColor,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = if (isSnapped) 3f else 1.5f,
                    pathEffect = if (isSnapped) null else dashEffect
                )
            }

            val snappedY = guides.snappedY
            AlignmentSnapHelper.yTargets.forEach { normY ->
                val isSnapped = snappedY != null && abs(snappedY - normY) < 0.001f
                val y = size.height * (0.5f + normY)
                drawLine(
                    color = if (isSnapped) activeSnapColor else subtleGridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = if (isSnapped) 3f else 1.5f,
                    pathEffect = if (isSnapped) null else dashEffect
                )
            }
        }

        val snappedRot = guides.snappedRotation
        if (snappedRot != null) {
            Surface(
                color = activeSnapColor.copy(alpha = 0.9f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
            ) {
                Text(
                    text = "${snappedRot.roundToInt()}°",
                    color = Color(0xFF0B1220),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}
