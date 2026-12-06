package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.CameraScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.PermissionOnboardingScreen
import com.example.ui.theme.GeoSnapTheme
import com.example.viewmodel.CameraViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            GeoSnapTheme {
                GeoSnapRoot()
            }
        }
    }
}

@Composable
private fun GeoSnapRoot(
    cameraViewModel: CameraViewModel = viewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by cameraViewModel.uiState.collectAsStateWithLifecycle()

    fun checkCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    var hasCameraPermission by remember { mutableStateOf(checkCameraPermission()) }
    var deniedOnce by remember { mutableStateOf(false) }

    val requiredPermissions = remember {
        buildList {
            add(Manifest.permission.CAMERA)
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }.toTypedArray()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        val cameraGranted = results[Manifest.permission.CAMERA] == true || checkCameraPermission()
        hasCameraPermission = cameraGranted
        if (!cameraGranted) {
            deniedOnce = true
        } else {
            cameraViewModel.startLocationTracking()
        }
    }

    val locationOnlyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        cameraViewModel.startLocationTracking()
    }

    // Re-check permissions & manage GPS updates across lifecycle transitions
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    val camGranted = checkCameraPermission()
                    hasCameraPermission = camGranted
                    if (camGranted) {
                        cameraViewModel.startLocationTracking()
                        cameraViewModel.refreshGallery()
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    cameraViewModel.stopLocationTracking()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            cameraViewModel.stopLocationTracking()
        }
    }

    LaunchedEffect(hasCameraPermission) {
        if (hasCameraPermission) {
            cameraViewModel.startLocationTracking()
        }
    }

    when {
        !hasCameraPermission -> {
            PermissionOnboardingScreen(
                wasPreviouslyDenied = deniedOnce,
                onRequestPermissions = { permissionLauncher.launch(requiredPermissions) },
                onOpenSettings = {
                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null),
                    )
                    context.startActivity(intent)
                },
            )
        }

        uiState.showGallery -> {
            GalleryScreen(
                photos = uiState.galleryPhotos,
                selectedPhoto = uiState.selectedGalleryPhoto,
                onSelectPhoto = { cameraViewModel.selectGalleryPhoto(it) },
                onDeletePhoto = { cameraViewModel.deletePhoto(it.uri) },
                onBack = { cameraViewModel.closeGallery() },
            )
        }

        else -> {
            CameraScreen(
                uiState = uiState,
                viewModel = cameraViewModel,
                onRequestLocationPermission = {
                    locationOnlyLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                        )
                    )
                },
            )
        }
    }
}
