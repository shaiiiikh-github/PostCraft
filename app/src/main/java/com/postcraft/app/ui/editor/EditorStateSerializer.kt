package com.postcraft.app.ui.editor

import com.postcraft.app.domain.AspectRatioPreset
import com.postcraft.app.domain.BackgroundSource
import com.postcraft.app.domain.EditorState
import com.postcraft.app.domain.OverlayConfig
import com.postcraft.app.domain.OverlayMode
import com.postcraft.app.domain.SamplePresets
import com.postcraft.app.domain.TextAlignOption
import com.postcraft.app.domain.TextEffect
import com.postcraft.app.domain.TextLayer

/**
 * Pure-Kotlin JSON serializer for saving essential [EditorState] across configuration changes
 * and process death via [androidx.lifecycle.SavedStateHandle] without external dependencies.
 */
object EditorStateSerializer {

    fun toJson(state: EditorState): String = buildString {
        append('{')
        appendField("ratio", state.aspectRatio.name)
        append(',')
        appendField("safeZones", state.showSafeZones)
        append(',')
        appendField("selectedLayerId", state.selectedLayerId)
        append(',')
        appendKey("background")
        append('{')
        when (val bg = state.background) {
            is BackgroundSource.Photo -> {
                appendField("type", "photo")
                append(',')
                appendField("uri", bg.uriString)
                append(',')
                appendField("scale", bg.scale.toDouble())
                append(',')
                appendField("panX", bg.panX.toDouble())
                append(',')
                appendField("panY", bg.panY.toDouble())
            }
            is BackgroundSource.SolidColor -> {
                appendField("type", "solid")
                append(',')
                appendField("color", bg.colorArgb)
            }
            is BackgroundSource.Gradient -> {
                appendField("type", "gradient")
                append(',')
                appendField("top", bg.topColorArgb)
                append(',')
                appendField("bottom", bg.bottomColorArgb)
            }
        }
        append('}')
        append(',')
        appendKey("overlay")
        append('{')
        appendField("mode", state.overlay.mode.name)
        append(',')
        appendField("opacity", state.overlay.opacity.toDouble())
        append(',')
        appendField("fade", state.overlay.isGradientFade)
        append(',')
        appendField("color", state.overlay.colorArgb)
        append('}')
        append(',')
        appendKey("layers")
        append('[')
        state.textLayers.forEachIndexed { idx, layer ->
            if (idx > 0) append(',')
            append('{')
            appendField("id", layer.id); append(',')
            appendField("text", layer.text); append(',')
            appendField("cx", layer.centerX.toDouble()); append(',')
            appendField("cy", layer.centerY.toDouble()); append(',')
            appendField("scale", layer.scale.toDouble()); append(',')
            appendField("rot", layer.rotationDegrees.toDouble()); append(',')
            appendField("fontId", layer.fontId); append(',')
            appendField("color", layer.colorArgb); append(',')
            appendField("size", layer.fontSizeRefPx.toDouble()); append(',')
            appendField("align", layer.alignment.name); append(',')
            appendField("upper", layer.uppercase); append(',')
            appendField("ls", layer.letterSpacingEm.toDouble()); append(',')
            appendField("lh", layer.lineHeightMultiplier.toDouble()); append(',')
            appendField("alpha", layer.opacity.toDouble()); append(',')
            appendField("effect", layer.effect.name)
            append('}')
        }
        append(']')
        append(',')
        appendKey("recentColors")
        append('[')
        state.recentColors.forEachIndexed { idx, c ->
            if (idx > 0) append(',')
            append(c)
        }
        append(']')
        append('}')
    }

    @Suppress("UNCHECKED_CAST")
    fun fromJson(raw: String): EditorState? = runCatching {
        val root = MiniJsonParser(raw).parseObject()
        val ratio = AspectRatioPreset.fromName(root["ratio"] as? String)
        val safeZones = (root["safeZones"] as? Boolean) ?: false
        val selectedLayerId = (root["selectedLayerId"] as? String)?.takeIf { it.isNotEmpty() }

        val bgMap = root["background"] as Map<String, Any?>
        val background = when (bgMap["type"] as? String) {
            "photo" -> BackgroundSource.Photo(
                uriString = bgMap["uri"] as String,
                scale = (bgMap["scale"] as? Number)?.toFloat() ?: 1f,
                panX = (bgMap["panX"] as? Number)?.toFloat() ?: 0f,
                panY = (bgMap["panY"] as? Number)?.toFloat() ?: 0f
            )
            "solid" -> BackgroundSource.SolidColor(
                colorArgb = (bgMap["color"] as Number).toInt()
            )
            else -> BackgroundSource.Gradient(
                topColorArgb = (bgMap["top"] as? Number)?.toInt()
                    ?: SamplePresets.defaultGradient.topColorArgb,
                bottomColorArgb = (bgMap["bottom"] as? Number)?.toInt()
                    ?: SamplePresets.defaultGradient.bottomColorArgb
            )
        }

        val overlayMap = root["overlay"] as? Map<String, Any?>
        val overlay = if (overlayMap != null) {
            OverlayConfig(
                mode = OverlayMode.fromName(overlayMap["mode"] as? String),
                opacity = (overlayMap["opacity"] as? Number)?.toFloat() ?: 0.75f,
                isGradientFade = (overlayMap["fade"] as? Boolean) ?: false,
                colorArgb = (overlayMap["color"] as? Number)?.toInt() ?: 0xFF14213D.toInt()
            )
        } else {
            OverlayConfig()
        }

        val rawLayers = root["layers"] as? List<Map<String, Any?>> ?: emptyList()
        val layers = rawLayers.map { o ->
            TextLayer(
                id = o["id"] as String,
                text = o["text"] as String,
                centerX = (o["cx"] as? Number)?.toFloat() ?: 0f,
                centerY = (o["cy"] as? Number)?.toFloat() ?: 0f,
                scale = (o["scale"] as? Number)?.toFloat() ?: 1f,
                rotationDegrees = (o["rot"] as? Number)?.toFloat() ?: 0f,
                fontId = (o["fontId"] as? String) ?: "light",
                colorArgb = (o["color"] as? Number)?.toInt() ?: 0xFFFFFFFF.toInt(),
                fontSizeRefPx = (o["size"] as? Number)?.toFloat() ?: 54f,
                alignment = TextAlignOption.fromName(o["align"] as? String),
                uppercase = (o["upper"] as? Boolean) ?: true,
                letterSpacingEm = (o["ls"] as? Number)?.toFloat() ?: 0.14f,
                lineHeightMultiplier = (o["lh"] as? Number)?.toFloat() ?: 1.3f,
                opacity = (o["alpha"] as? Number)?.toFloat() ?: 1f,
                effect = TextEffect.fromName(o["effect"] as? String)
            )
        }

        val rawRecent = root["recentColors"] as? List<Number> ?: emptyList()
        val recentColors = rawRecent.map { it.toInt() }.ifEmpty { SamplePresets.initialRecentColors }

        EditorState(
            aspectRatio = ratio,
            background = background,
            overlay = overlay,
            textLayers = layers,
            selectedLayerId = selectedLayerId,
            showSafeZones = safeZones,
            recentColors = recentColors
        )
    }.getOrNull()

    private fun StringBuilder.appendKey(key: String) {
        appendEscapedString(key)
        append(':')
    }

    private fun StringBuilder.appendField(key: String, value: String?) {
        appendKey(key)
        if (value == null) append("null") else appendEscapedString(value)
    }

    private fun StringBuilder.appendField(key: String, value: Boolean) {
        appendKey(key)
        append(value)
    }

    private fun StringBuilder.appendField(key: String, value: Int) {
        appendKey(key)
        append(value)
    }

    private fun StringBuilder.appendField(key: String, value: Double) {
        appendKey(key)
        append(value)
    }

    private fun StringBuilder.appendEscapedString(value: String) {
        append('"')
        for (ch in value) {
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) {
                    append("\\u").append(ch.code.toString(16).padStart(4, '0'))
                } else {
                    append(ch)
                }
            }
        }
        append('"')
    }

    private class MiniJsonParser(private val src: String) {
        private var pos = 0

        fun parseObject(): Map<String, Any?> {
            skipWhitespace()
            expect('{')
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (peek() == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> error("Unexpected char at $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (peek() == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> error("Unexpected char in array at $pos")
                }
            }
        }

        private fun parseValue(): Any? {
            skipWhitespace()
            return when (val ch = peek()) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> { expectLiteral("true"); true }
                'f' -> { expectLiteral("false"); false }
                'n' -> { expectLiteral("null"); null }
                '-', in '0'..'9' -> parseNumber()
                else -> error("Unexpected char '$ch' at $pos")
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        val esc = src[pos++]
                        when (esc) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'u' -> {
                                val hex = src.substring(pos, pos + 4)
                                pos += 4
                                sb.append(hex.toInt(16).toChar())
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            error("Unterminated string")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (src[pos] == '-') pos++
            while (pos < src.length && src[pos] in '0'..'9') pos++
            var isFloat = false
            if (pos < src.length && src[pos] == '.') {
                isFloat = true
                pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            val token = src.substring(start, pos)
            return if (isFloat) token.toDouble() else token.toLong()
        }

        private fun expect(expected: Char) {
            if (pos >= src.length || src[pos] != expected) {
                error("Expected '$expected' at $pos")
            }
            pos++
        }

        private fun expectLiteral(literal: String) {
            if (!src.startsWith(literal, pos)) error("Expected '$literal' at $pos")
            pos += literal.length
        }

        private fun peek(): Char = if (pos < src.length) src[pos] else '\u0000'

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }
    }
}
