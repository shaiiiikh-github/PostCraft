package com.postcraft.app.ui.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.postcraft.app.R
import com.postcraft.app.ui.editor.EditorScreen
import com.postcraft.app.ui.editor.EditorViewModel
import com.postcraft.app.ui.start.StartScreen

private object Routes {
    const val START = "start"
    const val EDITOR = "editor"
}

@Composable
fun PostCraftNavHost(
    pendingSharedImageUri: Uri? = null,
    onSharedImageConsumed: () -> Unit = {},
    editorViewModel: EditorViewModel = viewModel()
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var navigateAfterPick by remember { mutableStateOf(false) }

    LaunchedEffect(pendingSharedImageUri) {
        if (pendingSharedImageUri != null) {
            editorViewModel.startWithSharedPhoto(pendingSharedImageUri)
            navController.navigate(Routes.EDITOR) {
                popUpTo(Routes.START) { inclusive = false }
                launchSingleTop = true
            }
            onSharedImageConsumed()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            if (navigateAfterPick) {
                editorViewModel.startWithPhoto(uri)
                navController.navigate(Routes.EDITOR) {
                    launchSingleTop = true
                }
            } else {
                editorViewModel.setPhoto(uri)
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            if (navigateAfterPick) {
                editorViewModel.startWithPhoto(uri)
                navController.navigate(Routes.EDITOR) {
                    launchSingleTop = true
                }
            } else {
                editorViewModel.setPhoto(uri)
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = editorViewModel.createCameraImageUri()
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            editorViewModel.notifyMessage(context.getString(R.string.camera_permission_denied))
        }
    }

    fun launchCamera(fromStartScreen: Boolean) {
        navigateAfterPick = fromStartScreen
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            val uri = editorViewModel.createCameraImageUri()
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    NavHost(
        navController = navController,
        startDestination = Routes.START
    ) {
        composable(Routes.START) {
            StartScreen(
                onPickPhoto = {
                    navigateAfterPick = true
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onTakePhoto = { launchCamera(fromStartScreen = true) },
                onOpenSampleDemo = {
                    editorViewModel.startWithDemo()
                    navController.navigate(Routes.EDITOR) { launchSingleTop = true }
                },
                onOpenGradientCanvas = {
                    editorViewModel.startWithGradient()
                    navController.navigate(Routes.EDITOR) { launchSingleTop = true }
                }
            )
        }
        composable(Routes.EDITOR) {
            EditorScreen(
                viewModel = editorViewModel,
                onNavigateBack = { navController.popBackStack() },
                onPickPhoto = {
                    navigateAfterPick = false
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onTakePhoto = { launchCamera(fromStartScreen = false) }
            )
        }
    }
}
