package com.postcraft.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.IntentCompat
import com.postcraft.app.ui.navigation.PostCraftNavHost
import com.postcraft.app.ui.theme.PostCraftTheme

class MainActivity : ComponentActivity() {
    private var pendingSharedImageUri by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            pendingSharedImageUri = extractSharedImageUri(intent)
        }
        setContent {
            PostCraftTheme {
                PostCraftNavHost(
                    pendingSharedImageUri = pendingSharedImageUri,
                    onSharedImageConsumed = { pendingSharedImageUri = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractSharedImageUri(intent)?.let { uri ->
            pendingSharedImageUri = uri
        }
    }

    private fun extractSharedImageUri(intent: Intent?): Uri? {
        if (intent?.action != Intent.ACTION_SEND) return null
        if (intent.type?.startsWith("image/") != true) return null
        val streamUri = IntentCompat.getParcelableExtra(
            intent,
            Intent.EXTRA_STREAM,
            Uri::class.java
        )
        if (streamUri != null) return streamUri
        return intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
    }
}
