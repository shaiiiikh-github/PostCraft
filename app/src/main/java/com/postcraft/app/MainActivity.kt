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
import com.postcraft.app.ui.navigation.PostCraftNavHost
import com.postcraft.app.ui.theme.PostCraftTheme
import com.postcraft.app.util.ShareIntentHelper

class MainActivity : ComponentActivity() {
    private var pendingSharedImageUri by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            pendingSharedImageUri = ShareIntentHelper.extractImageUri(intent, contentResolver)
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
        ShareIntentHelper.extractImageUri(intent, contentResolver)?.let { uri ->
            pendingSharedImageUri = uri
        }
    }
}
