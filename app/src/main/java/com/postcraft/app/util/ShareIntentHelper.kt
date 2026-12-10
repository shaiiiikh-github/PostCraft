package com.postcraft.app.util

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat
import java.util.Locale

object ShareIntentHelper {
    private val imageExtensions = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "bmp", "gif")

    fun extractImageUri(intent: Intent?, contentResolver: ContentResolver): Uri? {
        if (intent == null) return null
        val candidate: Uri? = when (intent.action) {
            Intent.ACTION_SEND -> {
                IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    ?.firstOrNull()
                    ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            }
            Intent.ACTION_VIEW, Intent.ACTION_EDIT -> {
                intent.data ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            }
            else -> null
        }
        if (candidate == null) return null

        val mime = intent.type
        if (isImageMime(mime)) return candidate

        val resolvedMime = runCatching { contentResolver.getType(candidate) }.getOrNull()
        if (isImageMime(resolvedMime)) return candidate

        if (isLikelyImageUriPath(candidate.toString())) return candidate
        return null
    }

    fun isImageMime(mimeType: String?): Boolean {
        if (mimeType.isNullOrBlank()) return false
        return mimeType.lowercase(Locale.US).startsWith("image/")
    }

    fun isLikelyImageUriPath(uriString: String): Boolean {
        val clean = uriString.substringBefore('?').substringBefore('#')
        val dot = clean.lastIndexOf('.')
        if (dot < 0 || dot == clean.length - 1) return false
        val ext = clean.substring(dot + 1).lowercase(Locale.US)
        return ext in imageExtensions
    }
}
