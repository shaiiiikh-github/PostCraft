package com.postcraft.app.data

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Typeface
import android.os.Build
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.res.ResourcesCompat
import com.postcraft.app.domain.FontCatalog
import com.postcraft.app.domain.FontSpec
import java.io.File
import java.util.concurrent.ConcurrentHashMap

class FontTypefaceCache(context: Context) {
    private val appContext = context.applicationContext
    private val androidCache = ConcurrentHashMap<String, Typeface>()
    private val composeCache = ConcurrentHashMap<String, FontFamily>()

    fun resolveTypeface(fontId: String): Typeface {
        return androidCache.getOrPut(fontId) {
            val spec = FontCatalog.findById(fontId)
            loadAndroidTypeface(spec)
        }
    }

    @OptIn(ExperimentalTextApi::class)
    fun resolveComposeFontFamily(fontId: String): FontFamily {
        return composeCache.getOrPut(fontId) {
            val spec = FontCatalog.findById(fontId)
            val weight = FontWeight(spec.targetWeight)
            val style = if (spec.isItalic) FontStyle.Italic else FontStyle.Normal
            FontFamily(
                Font(
                    resId = spec.resId,
                    weight = weight,
                    style = style,
                    variationSettings = FontVariation.Settings(
                        FontVariation.weight(spec.targetWeight)
                    )
                )
            )
        }
    }

    private fun loadAndroidTypeface(spec: FontSpec): Typeface {
        runCatching {
            val fontFile = ensureCachedFontFile(spec)
            val builder = Typeface.Builder(fontFile)
            if (spec.targetWeight != 400) {
                builder.setFontVariationSettings("'wght' ${spec.targetWeight}")
            }
            builder.setWeight(spec.targetWeight)
            builder.setItalic(spec.isItalic)
            val built = builder.build()
            if (built != null) return built
        }

        val fallback = ResourcesCompat.getFont(appContext, spec.resId) ?: Typeface.DEFAULT
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Typeface.create(fallback, spec.targetWeight, spec.isItalic)
        } else {
            fallback
        }
    }

    @SuppressLint("ResourceType")
    private fun ensureCachedFontFile(spec: FontSpec): File {
        val dir = File(appContext.cacheDir, "fonts").apply { mkdirs() }
        val target = File(dir, "${spec.id}.ttf")
        if (!target.exists() || target.length() == 0L) {
            appContext.resources.openRawResource(spec.resId).use { input ->
                target.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        }
        return target
    }
}
