package com.postcraft.desktop

import com.postcraft.app.domain.EditorState
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.Surface
import java.awt.Desktop
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class DesktopExportFormat(
    val label: String,
    val extension: String,
    val skiaFormat: EncodedImageFormat
) {
    JPEG("JPEG", "jpg", EncodedImageFormat.JPEG),
    PNG("PNG", "png", EncodedImageFormat.PNG)
}

object DesktopMediaHelper {

    fun chooseImageFile(): File? {
        val dialog = FileDialog(null as Frame?, "Choose a photo", FileDialog.LOAD).apply {
            setFilenameFilter { _, name ->
                val lower = name.lowercase(Locale.US)
                lower.endsWith(".jpg") || lower.endsWith(".jpeg") ||
                    lower.endsWith(".png") || lower.endsWith(".webp") ||
                    lower.endsWith(".bmp")
            }
            isVisible = true
        }
        val dir = dialog.directory ?: return null
        val file = dialog.file ?: return null
        return File(dir, file)
    }

    fun loadSkiaImage(pathOrUri: String): Image? = runCatching {
        val file = File(pathOrUri.removePrefix("file:///").removePrefix("file:"))
        val target = if (file.exists()) file else File(pathOrUri)
        if (!target.exists()) return null
        Image.makeFromEncoded(target.readBytes())
    }.getOrNull()

    fun defaultExportDirectory(): File {
        val home = System.getProperty("user.home")
        return File(home, "Pictures/PostCraft").apply { mkdirs() }
    }

    fun buildExportFile(format: DesktopExportFormat): File {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return File(defaultExportDirectory(), "PostCraft_$stamp.${format.extension}")
    }

    fun exportFullResolution(
        state: EditorState,
        photoImage: Image?,
        fontCache: DesktopFontCache,
        format: DesktopExportFormat,
        jpegQuality: Int,
        outputFile: File
    ): Boolean = runCatching {
        val w = state.aspectRatio.exportWidth
        val h = state.aspectRatio.exportHeight
        val surface = Surface.makeRasterN32Premul(w, h)
        surface.use { s ->
            DesktopPostCraftRenderer.render(
                canvas = s.canvas,
                widthPx = w,
                heightPx = h,
                state = state,
                photoImage = photoImage,
                fontCache = fontCache
            )
            val snapshot = s.makeImageSnapshot()
            snapshot.use { img ->
                val quality = if (format == DesktopExportFormat.PNG) 100 else jpegQuality.coerceIn(50, 100)
                val data = img.encodeToData(format.skiaFormat, quality)
                    ?: return@runCatching false
                outputFile.parentFile?.mkdirs()
                outputFile.writeBytes(data.bytes)
            }
        }
        true
    }.getOrDefault(false)

    fun openFolderInExplorer(dir: File) {
        runCatching {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(dir)
            }
        }
    }
}
