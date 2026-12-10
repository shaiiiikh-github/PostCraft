package com.postcraft.desktop

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import com.postcraft.app.domain.SharedFontCatalog
import com.postcraft.app.domain.SharedFontSpec
import org.jetbrains.skia.Data
import org.jetbrains.skia.FontMgr
import org.jetbrains.skia.FontVariation as SkiaFontVariation
import org.jetbrains.skia.Typeface
import org.jetbrains.skia.paragraph.FontCollection
import org.jetbrains.skia.paragraph.TypefaceFontProvider
import java.util.concurrent.ConcurrentHashMap

class DesktopFontCache {
    private val fontBytesCache = ConcurrentHashMap<String, ByteArray>()
    private val skiaTypefaces = ConcurrentHashMap<String, Typeface>()
    private val composeFamilies = ConcurrentHashMap<String, FontFamily>()

    val fontProvider: TypefaceFontProvider = TypefaceFontProvider()
    val fontCollection: FontCollection = FontCollection()

    init {
        SharedFontCatalog.entries.forEach { spec ->
            val tf = resolveSkiaTypeface(spec.id)
            fontProvider.registerTypeface(tf, spec.id)
        }
        fontCollection.setDynamicFontManager(fontProvider)
        fontCollection.setDefaultFontManager(FontMgr.default)
    }

    fun resolveSkiaTypeface(fontId: String): Typeface {
        return skiaTypefaces.getOrPut(fontId) {
            val spec = SharedFontCatalog.findById(fontId)
            val bytes = loadFontBytes(spec)
            val base = FontMgr.default.makeFromData(Data.makeFromBytes(bytes))
                ?: error("Could not decode font: ${spec.ttfFileName}")
            if (spec.targetWeight != 400) {
                runCatching {
                    base.makeClone(SkiaFontVariation("wght", spec.targetWeight.toFloat()))
                }.getOrElse { base }
            } else {
                base
            }
        }
    }

    fun resolveComposeFontFamily(fontId: String): FontFamily {
        return composeFamilies.getOrPut(fontId) {
            val spec = SharedFontCatalog.findById(fontId)
            val bytes = loadFontBytes(spec)
            FontFamily(
                Font(
                    identity = spec.id,
                    data = bytes,
                    weight = FontWeight(spec.targetWeight),
                    style = if (spec.isItalic) FontStyle.Italic else FontStyle.Normal
                )
            )
        }
    }

    private fun loadFontBytes(spec: SharedFontSpec): ByteArray {
        return fontBytesCache.getOrPut(spec.id) {
            val stream = DesktopFontCache::class.java.getResourceAsStream("/${spec.ttfFileName}")
                ?: error("Missing bundled font resource: ${spec.ttfFileName}")
            stream.use { it.readBytes() }
        }
    }
}
