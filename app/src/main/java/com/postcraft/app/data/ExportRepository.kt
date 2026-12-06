package com.postcraft.app.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import com.postcraft.app.domain.EditorState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ExportFormat(
    val label: String,
    val extension: String,
    val mimeType: String,
    val compressFormat: Bitmap.CompressFormat
) {
    JPEG("JPEG", "jpg", "image/jpeg", Bitmap.CompressFormat.JPEG),
    PNG("PNG", "png", "image/png", Bitmap.CompressFormat.PNG)
}

data class ExportOptions(
    val format: ExportFormat = ExportFormat.JPEG,
    val jpegQuality: Int = 92
)

object ExportRepository {

    fun buildExportFileName(format: ExportFormat, timestampMs: Long = System.currentTimeMillis()): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(timestampMs))
        return "PostCraft_$stamp.${format.extension}"
    }

    fun renderFullResolutionBitmap(
        state: EditorState,
        photoBitmap: Bitmap?,
        typefaceResolver: (String) -> android.graphics.Typeface
    ): Bitmap {
        val width = state.aspectRatio.exportWidth
        val height = state.aspectRatio.exportHeight
        val output = createBitmap(width, height)
        PostCraftRenderer.render(
            canvas = Canvas(output),
            widthPx = width,
            heightPx = height,
            state = state,
            photoBitmap = photoBitmap,
            typefaceResolver = typefaceResolver
        )
        return output
    }

    suspend fun saveToGallery(
        context: Context,
        state: EditorState,
        photoBitmap: Bitmap?,
        typefaceCache: FontTypefaceCache,
        options: ExportOptions
    ): Uri? = withContext(Dispatchers.Default) {
        val bitmap = renderFullResolutionBitmap(state, photoBitmap, typefaceCache::resolveTypeface)
        try {
            withContext(Dispatchers.IO) {
                writeBitmapToMediaStore(context, bitmap, options)
            }
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    suspend fun createShareUri(
        context: Context,
        state: EditorState,
        photoBitmap: Bitmap?,
        typefaceCache: FontTypefaceCache,
        options: ExportOptions
    ): Uri? = withContext(Dispatchers.Default) {
        val bitmap = renderFullResolutionBitmap(state, photoBitmap, typefaceCache::resolveTypeface)
        try {
            withContext(Dispatchers.IO) {
                val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
                // Clean old cached share files
                exportDir.listFiles()?.forEach { it.delete() }
                val file = File(exportDir, buildExportFileName(options.format))
                file.outputStream().use { out ->
                    val quality = if (options.format == ExportFormat.PNG) 100 else options.jpegQuality.coerceIn(50, 100)
                    bitmap.compress(options.format.compressFormat, quality, out)
                }
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    private fun writeBitmapToMediaStore(
        context: Context,
        bitmap: Bitmap,
        options: ExportOptions
    ): Uri? {
        val resolver = context.contentResolver
        val fileName = buildExportFileName(options.format)
        val quality = if (options.format == ExportFormat.PNG) 100 else options.jpegQuality.coerceIn(50, 100)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, options.format.mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/PostCraft")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            val ok = runCatching {
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(options.format.compressFormat, quality, out)
                } ?: false
            }.getOrDefault(false)

            return if (ok) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri
            } else {
                resolver.delete(uri, null, null)
                null
            }
        } else {
            @Suppress("DEPRECATION")
            val picturesDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "PostCraft"
            ).apply { mkdirs() }
            val outFile = File(picturesDir, fileName)
            val wrote = runCatching {
                outFile.outputStream().use { out ->
                    bitmap.compress(options.format.compressFormat, quality, out)
                }
            }.getOrDefault(false)
            if (!wrote) return null

            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, options.format.mimeType)
                @Suppress("DEPRECATION")
                put(MediaStore.Images.Media.DATA, outFile.absolutePath)
            }
            return resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        }
    }
}
