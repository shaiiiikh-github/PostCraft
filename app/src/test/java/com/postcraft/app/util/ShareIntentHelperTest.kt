package com.postcraft.app.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareIntentHelperTest {

    @Test
    fun `isImageMime accepts image types and rejects non-image types`() {
        assertTrue(ShareIntentHelper.isImageMime("image/jpeg"))
        assertTrue(ShareIntentHelper.isImageMime("image/*"))
        assertTrue(ShareIntentHelper.isImageMime("IMAGE/PNG"))
        assertFalse(ShareIntentHelper.isImageMime("text/plain"))
        assertFalse(ShareIntentHelper.isImageMime("*/*"))
        assertFalse(ShareIntentHelper.isImageMime(null))
    }

    @Test
    fun `isLikelyImageUriPath detects common image extensions ignoring query params`() {
        assertTrue(ShareIntentHelper.isLikelyImageUriPath("file:///storage/emulated/0/Download/photo.jpg"))
        assertTrue(ShareIntentHelper.isLikelyImageUriPath("content://provider/image.webp?size=large"))
        assertTrue(ShareIntentHelper.isLikelyImageUriPath("content://provider/pic.HEIC"))
        assertFalse(ShareIntentHelper.isLikelyImageUriPath("content://provider/document.pdf"))
        assertFalse(ShareIntentHelper.isLikelyImageUriPath("content://provider/noext"))
    }
}
