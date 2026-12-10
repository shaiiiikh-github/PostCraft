package com.postcraft.app.util

import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object ColorUtils {
    val quickSwatches: List<Int> = listOf(
        0xFFFFFFFF.toInt(), // White
        0xFF000000.toInt(), // Black
        0xFFF4EFE6.toInt(), // Warm Cream
        0xFFE8A87C.toInt(), // Terracotta
        0xFFFF6B6B.toInt(), // Coral
        0xFFD62828.toInt(), // Crimson
        0xFFF7B2BD.toInt(), // Blush Pink
        0xFFCDB4DB.toInt(), // Lavender
        0xFF8ECAE6.toInt(), // Sky Blue
        0xFF219EBC.toInt(), // Cobalt Teal
        0xFF95D5B2.toInt(), // Mint
        0xFF52796F.toInt(), // Sage
        0xFFF6D55C.toInt(), // Mustard Gold
        0xFF2B2D42.toInt()  // Charcoal
    )

    val overlaySwatches: List<Int> = listOf(
        0xFF14213D.toInt(), // Midnight Navy
        0xFF3C1642.toInt(), // Deep Plum
        0xFF0B3B36.toInt(), // Forest Teal
        0xFF5C4033.toInt(), // Warm Sepia
        0xFFB85042.toInt(), // Terracotta
        0xFF9B2226.toInt(), // Crimson
        0xFF3A6EA5.toInt(), // Cobalt Blue
        0xFF52796F.toInt(), // Sage
        0xFFD97706.toInt(), // Warm Amber
        0xFFD4748E.toInt(), // Dusty Rose
        0xFF4A5D23.toInt(), // Olive
        0xFF2F3E46.toInt()  // Slate
    )

    fun hsvToArgb(hue: Float, saturation: Float, value: Float): Int {
        val h = ((hue % 360f) + 360f) % 360f
        val s = saturation.coerceIn(0f, 1f)
        val v = value.coerceIn(0f, 1f)
        val c = v * s
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = v - c

        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val r = ((r1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val g = ((g1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val b = ((b1 + m) * 255f).roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    fun argbToHsv(argb: Int): FloatArray {
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val delta = maxC - minC

        val hue = when {
            delta < 1e-5f -> 0f
            maxC == r -> 60f * (((g - b) / delta) % 6f)
            maxC == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }

        val sat = if (maxC < 1e-5f) 0f else delta / maxC
        return floatArrayOf(hue, sat, maxC)
    }

    fun formatHex(argb: Int): String =
        String.format(Locale.US, "#%06X", argb and 0xFFFFFF)

    fun parseHexOrNull(raw: String): Int? {
        val clean = raw.trim().removePrefix("#")
        return when (clean.length) {
            3 -> {
                val r = clean[0].digitToIntOrNull(16) ?: return null
                val g = clean[1].digitToIntOrNull(16) ?: return null
                val b = clean[2].digitToIntOrNull(16) ?: return null
                (0xFF shl 24) or ((r * 17) shl 16) or ((g * 17) shl 8) or (b * 17)
            }
            6 -> {
                val rgb = clean.toLongOrNull(16) ?: return null
                (0xFF000000L or rgb).toInt()
            }
            8 -> {
                val argb = clean.toLongOrNull(16) ?: return null
                argb.toInt()
            }
            else -> null
        }
    }
}
