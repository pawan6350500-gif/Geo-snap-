package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaActionSound
import android.os.Handler
import android.os.Looper
import android.util.Size
import android.view.Surface
import android.view.ViewGroup
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraState
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FaceRetouchingNatural
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GpsNotFixed
import androidx.compose.material.icons.filled.GpsOff
import androidx.compose.material.icons.filled.GridOff
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Timer10
import androidx.compose.material.icons.filled.Timer3
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.camera.BeautyGlSurfaceProcessor
import com.example.camera.FaceLandmarkTracker
import com.example.camera.LiveFaceArOverlay
import com.example.model.AspectRatioMode
import com.example.model.CameraFilter
import com.example.model.CapturedPhoto
import com.example.model.FlashModeOption
import com.example.model.NormalizedFaceData
import com.example.model.StampPosition
import com.example.model.StampTemplate
import com.example.model.TimerOption
import com.example.ui.components.FilterAndFrameCarousel
import com.example.ui.components.LiveSnapFrameOverlay
import com.example.ui.components.LiveStampOverlay
import com.example.ui.components.StampCustomizerSheet
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassScrim
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.OnSunburstAmber
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SnapCoral
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.SunburstAmber
import com.example.ui.theme.TelemetryCyan
import com.example.viewmodel.CameraViewModel
import com.example.viewmodel.GeoSnapUiState
import kotlinx.coroutines.delay
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt

private val RoseHighlight = Color(0xFFFF7EB3)

@Composable
fun CameraScreen(
    uiState: GeoSnapUiState,
    viewModel: CameraViewModel,
    onRequestLocationPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val captureExecutor = remember { Executors.newSingleThreadExecutor() }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val shutterSound = remember {
        runCatching {
            MediaActionSound().apply { load(MediaActionSound.SHUTTER_CLICK) }
        }.getOrNull()
    }

    // Hardware SurfaceView (CameraX PERFORMANCE default) for smooth 60fps full-screen live preview
    val previewView = remember(context) {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            implementationMode = PreviewView.ImplementationMode.PERFORMANCE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var focusIndicatorOffset by remember { mutableStateOf<Offset?>(null) }
    var isCameraReady by remember { mutableStateOf(false) }
    var isPreviewStreaming by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var rebindTrigger by remember { mutableIntStateOf(0) }
    var useGlBeautyEffect by remember { mutableStateOf(true) }
    var trackedFace by remember { mutableStateOf(NormalizedFaceData()) }
    var liveThumbnail by remember { mutableStateOf<ImageBitmap?>(null) }
    var filterToastVisible by remember { mutableStateOf(false) }
    var lastToastFilter by remember { mutableStateOf<CameraFilter?>(null) }

    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val latestIsFrontCamera by rememberUpdatedState(uiState.isFrontCamera)
    val beautyGlProcessor = remember {
        BeautyGlSurfaceProcessor(
            onGlFailure = {
                mainHandler.post {
                    if (useGlBeautyEffect) {
                        useGlBeautyEffect = false
                        rebindTrigger++
                    }
                }
            },
        )
    }
    val faceLandmarkTracker = remember {
        FaceLandmarkTracker(
            isFrontCameraProvider = { latestIsFrontCamera },
            viewportSizeProvider = {
                val w = previewView.width.takeIf { it > 0 } ?: 1080
                val h = previewView.height.takeIf { it > 0 } ?: 1920
                w to h
            },
            onFaceUpdated = { face ->
                beautyGlProcessor.updateFaceData(face)
                mainHandler.post {
                    trackedFace = face
                }
            },
            onThumbnailFrame = { bmp ->
                val imgBmp = bmp.asImageBitmap()
                mainHandler.post {
                    liveThumbnail = imgBmp
                }
            },
        )
    }

    // Clear stale face geometry & thumbnail cleanly when switching front/rear camera
    LaunchedEffect(uiState.isFrontCamera) {
        trackedFace = NormalizedFaceData()
        liveThumbnail = null
        beautyGlProcessor.updateFaceData(NormalizedFaceData())
    }

    // Push filter & 8-control AI Beauty updates to GPU shader smoothly (interpolated on GL thread)
    LaunchedEffect(uiState.selectedFilter, uiState.beautySettings) {
        beautyGlProcessor.updateParams(uiState.selectedFilter, uiState.beautySettings)
    }

    // Smooth Snapchat-style floating filter name toast on preset changes
    LaunchedEffect(uiState.selectedFilter) {
        if (lastToastFilter != null && lastToastFilter != uiState.selectedFilter) {
            filterToastVisible = true
            delay(1150L)
            filterToastVisible = false
        }
        lastToastFilter = uiState.selectedFilter
    }

    val latestZoomRatio by rememberUpdatedState(uiState.zoomRatio)
    val latestFlashMode by rememberUpdatedState(uiState.flashMode)

    DisposableEffect(Unit) {
        onDispose {
            runCatching { cameraProviderRef?.unbindAll() }
            runCatching { faceLandmarkTracker.close() }
            runCatching { beautyGlProcessor.release() }
            runCatching { shutterSound?.release() }
            analysisExecutor.shutdown()
            captureExecutor.shutdown()
        }
    }

    // Observe PreviewView stream state
    DisposableEffect(previewView) {
        val streamObserver = Observer<PreviewView.StreamState> { state ->
            isPreviewStreaming = (state == PreviewView.StreamState.STREAMING)
            if (isPreviewStreaming) {
                isCameraReady = true
                cameraError = null
            }
        }
        previewView.previewStreamState.observeForever(streamObserver)
        onDispose {
            previewView.previewStreamState.removeObserver(streamObserver)
        }
    }

    // Rebind camera cleanly only when returning from background (ON_PAUSE -> ON_RESUME)
    DisposableEffect(lifecycleOwner) {
        var hasPaused = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> hasPaused = true
                Lifecycle.Event.ON_RESUME -> {
                    if (hasPaused && (!isPreviewStreaming || cameraError != null)) {
                        hasPaused = false
                        rebindTrigger++
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Auto-hide tap-to-focus reticle
    LaunchedEffect(focusIndicatorOffset) {
        if (focusIndicatorOffset != null) {
            delay(950L)
            focusIndicatorOffset = null
        }
    }

    // Bind CameraX deterministically after PreviewView is posted/attached
    DisposableEffect(previewView, lifecycleOwner, uiState.isFrontCamera, useGlBeautyEffect, rebindTrigger) {
        var active = true
        var cameraStateObserver: Observer<CameraState>? = null
        var observedCamera: Camera? = null

        val hasCamPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasCamPerm) {
            isCameraReady = false
            cameraError = "Camera permission is required"
            return@DisposableEffect onDispose { }
        }

        isCameraReady = false
        cameraError = null

        val appContext = context.applicationContext
        val mainExecutor = ContextCompat.getMainExecutor(context)

        previewView.post {
            if (!active) return@post
            val providerFuture = ProcessCameraProvider.getInstance(appContext)
            providerFuture.addListener(
                {
                    if (!active) return@addListener
                    try {
                        val cameraProvider = providerFuture.get()
                        cameraProviderRef = cameraProvider

                        val preferredSelector = if (uiState.isFrontCamera) {
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        } else {
                            CameraSelector.DEFAULT_BACK_CAMERA
                        }
                        val selector = when {
                            cameraProvider.hasCamera(preferredSelector) -> preferredSelector
                            cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                            cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                            cameraProvider.availableCameraInfos.isNotEmpty() ->
                                cameraProvider.availableCameraInfos.first().cameraSelector
                            else -> null
                        }

                        if (selector == null) {
                            isCameraReady = false
                            cameraError = "No camera found on this device"
                            return@addListener
                        }

                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }

                        val imageCapture = ImageCapture.Builder()
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                            .setFlashMode(ImageCapture.FLASH_MODE_OFF)
                            .build()

                        val analysisResolution = ResolutionSelector.Builder()
                            .setResolutionStrategy(
                                ResolutionStrategy(
                                    Size(640, 480),
                                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                                )
                            )
                            .build()
                        val imageAnalysis = ImageAnalysis.Builder()
                            .setResolutionSelector(analysisResolution)
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                            .also { it.setAnalyzer(analysisExecutor, faceLandmarkTracker) }

                        cameraProvider.unbindAll()

                        var activeCapture = imageCapture
                        val cam = try {
                            if (useGlBeautyEffect) {
                                beautyGlProcessor.updateParams(uiState.selectedFilter, uiState.beautySettings)
                                // Tier 1: Full GPU AI Beauty + ML Kit face landmark tracker + live thumbnails
                                val fullGroup = UseCaseGroup.Builder()
                                    .addUseCase(preview)
                                    .addUseCase(imageCapture)
                                    .addUseCase(imageAnalysis)
                                    .addEffect(beautyGlProcessor.createCameraEffect())
                                    .build()
                                cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    selector,
                                    fullGroup,
                                )
                            } else {
                                cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    selector,
                                    preview,
                                    imageCapture,
                                    imageAnalysis,
                                )
                            }
                        } catch (_: Exception) {
                            // Tier 2: Drop ImageAnalysis if device camera HAL limits concurrent surfaces
                            try {
                                cameraProvider.unbindAll()
                                if (useGlBeautyEffect) {
                                    val slimGroup = UseCaseGroup.Builder()
                                        .addUseCase(preview)
                                        .addUseCase(imageCapture)
                                        .addEffect(beautyGlProcessor.createCameraEffect())
                                        .build()
                                    cameraProvider.bindToLifecycle(
                                        lifecycleOwner,
                                        selector,
                                        slimGroup,
                                    )
                                } else {
                                    cameraProvider.bindToLifecycle(
                                        lifecycleOwner,
                                        selector,
                                        preview,
                                        imageCapture,
                                    )
                                }
                            } catch (_: Exception) {
                                // Tier 3: Direct guaranteed preview + capture fallback
                                useGlBeautyEffect = false
                                cameraProvider.unbindAll()
                                val fallbackCapture = ImageCapture.Builder().build()
                                activeCapture = fallbackCapture
                                cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    selector,
                                    preview,
                                    fallbackCapture,
                                )
                            }
                        }

                        imageCaptureRef = activeCapture

                        val canUseFlash = cam.cameraInfo.hasFlashUnit() && !uiState.isFrontCamera
                        activeCapture.flashMode = if (canUseFlash) {
                            latestFlashMode.toCameraXFlashMode()
                        } else {
                            ImageCapture.FLASH_MODE_OFF
                        }

                        boundCamera = cam
                        isCameraReady = true
                        cameraError = null

                        cam.cameraInfo.zoomState.value?.let { zs ->
                            viewModel.updateZoomBounds(zs.minZoomRatio, zs.maxZoomRatio)
                        }

                        val stateObs = Observer<CameraState> { state ->
                            val err = state.error
                            if (err != null) {
                                val readable = when (err.code) {
                                    CameraState.ERROR_CAMERA_IN_USE,
                                    CameraState.ERROR_MAX_CAMERAS_IN_USE ->
                                        "Camera is being used by another app. Close it and tap Retry."
                                    CameraState.ERROR_CAMERA_DISABLED ->
                                        "Camera access is turned off in device settings."
                                    CameraState.ERROR_CAMERA_FATAL_ERROR ->
                                        "Camera hardware error. Tap Retry to reconnect."
                                    else ->
                                        "Camera disconnected (${err.code}). Tap Retry."
                                }
                                cameraError = readable
                                isCameraReady = false
                            } else if (state.type == CameraState.Type.OPEN) {
                                cameraError = null
                                isCameraReady = true
                            }
                        }
                        observedCamera = cam
                        cameraStateObserver = stateObs
                        cam.cameraInfo.cameraState.observe(lifecycleOwner, stateObs)
                    } catch (e: Exception) {
                        isCameraReady = false
                        cameraError = e.localizedMessage ?: "Unable to start camera"
                    }
                },
                mainExecutor,
            )
        }

        onDispose {
            active = false
            cameraStateObserver?.let { obs ->
                observedCamera?.cameraInfo?.cameraState?.removeObserver(obs)
            }
            imageCaptureRef = null
            boundCamera = null
        }
    }

    // Sync flash mode cleanly without rebinding camera
    LaunchedEffect(uiState.flashMode, uiState.isFrontCamera, imageCaptureRef, boundCamera) {
        val capture = imageCaptureRef ?: return@LaunchedEffect
        val hasFlash = boundCamera?.cameraInfo?.hasFlashUnit() == true && !uiState.isFrontCamera
        capture.flashMode = if (hasFlash) {
            uiState.flashMode.toCameraXFlashMode()
        } else {
            ImageCapture.FLASH_MODE_OFF
        }
    }

    // Sync zoom ratio cleanly
    LaunchedEffect(uiState.zoomRatio, boundCamera) {
        boundCamera?.cameraControl?.setZoomRatio(uiState.zoomRatio)
    }

    fun executeCaptureNow() {
        val capture = imageCaptureRef
        if (capture == null || !isCameraReady) {
            viewModel.onCaptureFailed("Camera is starting… please wait")
            return
        }
        val rotation = previewView.display?.rotation ?: Surface.ROTATION_0
        capture.targetRotation = rotation

        runCatching { shutterSound?.play(MediaActionSound.SHUTTER_CLICK) }
        viewModel.beginCapture()

        capture.takePicture(
            captureExecutor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    viewModel.processAndSaveCapturedImage(image)
                }

                override fun onError(exception: ImageCaptureException) {
                    viewModel.onCaptureFailed("Capture failed: ${exception.message ?: "error"}")
                }
            },
        )
    }

    val isFullScreenPreview = uiState.aspectRatio == AspectRatioMode.RATIO_16_9

    // Full-Screen Dark Luxury Camera Canvas
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack),
    ) {
        // LAYER 1: Full-Screen Edge-to-Edge Live Camera Stage
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            val frameModifier = if (isFullScreenPreview) {
                Modifier.fillMaxSize()
            } else {
                val frameAspect = uiState.aspectRatio.ratioWidth.toFloat() / uiState.aspectRatio.ratioHeight.toFloat()
                val safeMaxHeight = (maxHeight - 250.dp).coerceAtLeast(240.dp)
                val containerAspect = maxWidth / safeMaxHeight
                val fittedW = if (containerAspect > frameAspect) safeMaxHeight * frameAspect else maxWidth
                val fittedH = if (containerAspect > frameAspect) safeMaxHeight else maxWidth / frameAspect
                Modifier
                    .offset(y = (-24).dp)
                    .width(fittedW)
                    .height(fittedH)
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
            }

            Box(
                modifier = frameModifier
                    .background(Color.Black)
                    .pointerInput(boundCamera) {
                        detectTransformGestures { _, _, zoomChange, _ ->
                            if (zoomChange != 1f) {
                                viewModel.setZoomRatio(latestZoomRatio * zoomChange)
                            }
                        }
                    }
                    .pointerInput(previewView, boundCamera) {
                        detectTapGestures { offset ->
                            focusIndicatorOffset = offset
                            val cam = boundCamera ?: return@detectTapGestures
                            val point = previewView.meteringPointFactory.createPoint(offset.x, offset.y)
                            val action = FocusMeteringAction.Builder(point)
                                .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                .build()
                            cam.cameraControl.startFocusAndMetering(action)
                        }
                    },
            ) {
                // Unclipped Hardware CameraX PreviewView
                AndroidView(
                    factory = { previewView },
                    modifier = Modifier.fillMaxSize(),
                )

                // Soft fallback overlay ONLY when hardware GL shader is unavailable
                if (!useGlBeautyEffect) {
                    FilterAtmosphereOverlay(filter = uiState.selectedFilter)
                }

                // Live ML Kit-Tracked Snapchat AR Face Lens Overlay
                LiveFaceArOverlay(
                    face = trackedFace,
                    lens = uiState.selectedFilter.look.arLens,
                )

                // Rule-of-Thirds Composition Grid
                if (uiState.stampConfig.showGrid) {
                    CompositionGridOverlay()
                }

                // Creative Frame Overlay
                LiveSnapFrameOverlay(frameStyle = uiState.stampConfig.frameStyle)

                // Live GPS Stamp Overlay — safely clear of floating top/bottom chrome in 16:9 full-screen
                val stampClearanceMod = if (
                    isFullScreenPreview &&
                    uiState.stampConfig.template != StampTemplate.POSTCARD
                ) {
                    if (uiState.stampConfig.position == StampPosition.TOP) {
                        Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(top = 132.dp)
                    } else {
                        Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                            .padding(bottom = 228.dp)
                    }
                } else {
                    Modifier.fillMaxSize()
                }
                LiveStampOverlay(
                    config = uiState.stampConfig,
                    location = uiState.location,
                    dateTime = uiState.dateTime,
                    modifier = stampClearanceMod,
                )

                // Tap-to-Focus Reticle
                focusIndicatorOffset?.let { offset ->
                    val sizePx = with(LocalDensity.current) { 64.dp.toPx() }
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (offset.x - sizePx / 2f).roundToInt(),
                                    (offset.y - sizePx / 2f).roundToInt(),
                                )
                            }
                            .size(64.dp)
                            .border(2.dp, SunburstAmber, CircleShape),
                    )
                }
            }
        }

        // LAYER 2: Floating Top Dark Glass Controls & Live GPS Telemetry
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xD806090F),
                            Color(0x8806090F),
                            Color.Transparent,
                        ),
                    )
                )
                .statusBarsPadding()
                .padding(bottom = 14.dp),
        ) {
            TopCameraControlBar(
                flashMode = uiState.flashMode,
                timerOption = uiState.timerOption,
                aspectRatio = uiState.aspectRatio,
                showGrid = uiState.stampConfig.showGrid,
                onFlashClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.cycleFlashMode()
                },
                onTimerClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.cycleTimer()
                },
                onAspectRatioClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.cycleAspectRatio()
                },
                onGridClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.toggleGrid()
                },
                onStampStudioClick = { viewModel.setStampSheetVisible(true) },
            )

            GpsStatusPill(
                uiState = uiState,
                onClick = {
                    if (!uiState.location.hasPermission) {
                        onRequestLocationPermission()
                    } else {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.refreshLocation()
                    }
                },
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp),
            )

            // AI Beauty Status Toggle Pill + Zoom Selector Row
            if (isCameraReady) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val beautyActive = uiState.beautySettings.enabled
                    val pillAccent = if (uiState.selectedFilter == CameraFilter.KOREAN_GLASS) {
                        RoseHighlight
                    } else {
                        SunburstAmber
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xAD0B1018))
                            .border(
                                1.dp,
                                if (beautyActive) pillAccent.copy(alpha = 0.72f) else GlassBorder,
                                RoundedCornerShape(50),
                            )
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.toggleBeautyEnabled()
                            }
                            .padding(horizontal = 11.dp, vertical = 6.dp)
                            .testTag("btn_quick_beauty_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FaceRetouchingNatural,
                            contentDescription = stringResource(R.string.cd_toggle_beauty),
                            tint = if (beautyActive) pillAccent else Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = buildString {
                                append(if (beautyActive) "AI Beauty" else "Beauty OFF")
                                if (uiState.selectedFilter != CameraFilter.NORMAL) {
                                    append(" • ")
                                    append(uiState.selectedFilter.displayName)
                                }
                                if (trackedFace.hasFace) {
                                    append(" • Face")
                                }
                            },
                            color = Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    ZoomSelectorBar(
                        currentZoom = uiState.zoomRatio,
                        maxZoom = uiState.maxZoomRatio,
                        onSelectZoom = { viewModel.setZoomRatio(it) },
                    )
                }
            }
        }

        // LAYER 3: Smooth Floating Filter Switch Toast
        AnimatedVisibility(
            visible = filterToastVisible,
            enter = fadeIn() + scaleIn(initialScale = 0.88f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f),
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-64).dp),
        ) {
            val activeFilter = uiState.selectedFilter
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xC80A0E16))
                    .border(
                        1.dp,
                        if (activeFilter == CameraFilter.KOREAN_GLASS) RoseHighlight.copy(alpha = 0.8f)
                        else SunburstAmber.copy(alpha = 0.7f),
                        RoundedCornerShape(50),
                    )
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = if (activeFilter == CameraFilter.KOREAN_GLASS) RoseHighlight else SunburstAmber,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = activeFilter.displayName,
                    color = Color.White,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                )
                Text(
                    text = activeFilter.badgeTag,
                    color = if (activeFilter == CameraFilter.KOREAN_GLASS) RoseHighlight else SunburstAmber,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                )
            }
        }

        // LAYER 4: Initializing / Error / Countdown / Shutter Flash Overlays
        if (!isCameraReady && !isPreviewStreaming && cameraError == null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(18.dp))
                    .background(GlassScrim)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator(
                    color = SunburstAmber,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(28.dp),
                )
                Text(
                    text = stringResource(R.string.camera_starting),
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }

        cameraError?.let { errorMsg ->
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xEE11161F))
                    .border(1.dp, SnapCoral.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = SnapCoral,
                    modifier = Modifier.size(34.dp),
                )
                Text(
                    text = stringResource(R.string.camera_error_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = errorMsg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = { rebindTrigger++ },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SunburstAmber,
                        contentColor = OnSunburstAmber,
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("btn_retry_camera"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.camera_retry),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = uiState.countdownSeconds > 0,
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .clip(CircleShape)
                    .background(GlassScrim)
                    .border(3.dp, SunburstAmber, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = uiState.countdownSeconds.toString(),
                    color = SunburstAmber,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 54.sp,
                )
            }
        }

        AnimatedVisibility(
            visible = uiState.showShutterFlash,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.82f)),
            )
        }

        // LAYER 5: Floating Bottom Dark Gradient Scrim with Filter Carousel, Beauty Studio & Shutter Deck
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xB806090F),
                            Color(0xEE06090F),
                        ),
                    )
                )
                .navigationBarsPadding()
                .padding(top = 18.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            FilterAndFrameCarousel(
                selectedFilter = uiState.selectedFilter,
                selectedFrame = uiState.stampConfig.frameStyle,
                beautySettings = uiState.beautySettings,
                liveThumbnail = liveThumbnail,
                onFilterSelected = { viewModel.selectFilter(it) },
                onFrameSelected = { viewModel.selectFrameStyle(it) },
                onBeautyPresetSelected = { viewModel.selectBeautyPreset(it) },
                onSmoothnessChanged = { viewModel.updateBeautySmoothness(it) },
                onGlowChanged = { viewModel.updateBeautyGlow(it) },
                onBrightnessChanged = { viewModel.updateBeautyBrightness(it) },
                onShadowCorrectionChanged = { viewModel.updateBeautyShadowCorrection(it) },
                onLipTintChanged = { viewModel.updateBeautyLipTint(it) },
                onBlushChanged = { viewModel.updateBeautyBlush(it) },
                onEyeEnhanceChanged = { viewModel.updateBeautyEyeEnhance(it) },
                onFaceReshapeChanged = { viewModel.updateBeautyFaceReshape(it) },
            )

            Spacer(modifier = Modifier.height(14.dp))

            BottomShutterDeck(
                latestPhoto = uiState.galleryPhotos.firstOrNull(),
                isCapturing = uiState.isCapturing,
                isCameraReady = isCameraReady,
                isTimerRunning = uiState.countdownSeconds > 0,
                onGalleryClick = { viewModel.openGallery() },
                onShutterClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.triggerCaptureWithTimer { executeCaptureNow() }
                },
                onFlipCameraClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.toggleCameraLens()
                },
            )
        }

        // LAYER 6: Floating Status Banner (Saved to Gallery with 1-tap View)
        AnimatedVisibility(
            visible = uiState.statusBannerMessage != null,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 142.dp),
        ) {
            uiState.statusBannerMessage?.let { msg ->
                val savedPhoto = uiState.lastSavedPhoto
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xEE101824))
                        .border(1.dp, SunburstAmber.copy(alpha = 0.7f), RoundedCornerShape(50))
                        .clickable(enabled = savedPhoto != null) {
                            savedPhoto?.let { viewModel.openPhotoInGallery(it) }
                        }
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                        .testTag("status_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = SignalEmerald,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = msg,
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (savedPhoto != null) {
                        Text(
                            text = stringResource(R.string.view_photo),
                            color = SunburstAmber,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // LAYER 7: GPS Stamp Customizer Bottom Sheet
        if (uiState.showStampSheet) {
            StampCustomizerSheet(
                config = uiState.stampConfig,
                onDismiss = { viewModel.setStampSheetVisible(false) },
                onTemplateSelected = { viewModel.selectTemplate(it) },
                onPositionSelected = { viewModel.setStampPosition(it) },
                onToggleAddress = { viewModel.toggleShowAddress(it) },
                onToggleCoordinates = { viewModel.toggleShowCoordinates(it) },
                onToggleDateTime = { viewModel.toggleShowDateTime(it) },
                onToggleTelemetry = { viewModel.toggleShowTelemetry(it) },
                onToggleMapBadge = { viewModel.toggleShowMapBadge(it) },
                onToggle24Hour = { viewModel.toggle24HourFormat(it) },
                onCustomTagChanged = { viewModel.updateCustomTag(it) },
            )
        }
    }
}

@Composable
private fun TopCameraControlBar(
    flashMode: FlashModeOption,
    timerOption: TimerOption,
    aspectRatio: AspectRatioMode,
    showGrid: Boolean,
    onFlashClick: () -> Unit,
    onTimerClick: () -> Unit,
    onAspectRatioClick: () -> Unit,
    onGridClick: () -> Unit,
    onStampStudioClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val flashIcon = when (flashMode) {
            FlashModeOption.AUTO -> Icons.Filled.FlashAuto
            FlashModeOption.ON -> Icons.Filled.FlashOn
            FlashModeOption.OFF -> Icons.Filled.FlashOff
        }
        TopActionIcon(
            icon = flashIcon,
            contentDescription = stringResource(R.string.cd_flash_mode),
            active = flashMode != FlashModeOption.OFF,
            onClick = onFlashClick,
            testTag = "btn_flash",
        )

        val timerIcon = when (timerOption) {
            TimerOption.OFF -> Icons.Filled.Timer
            TimerOption.THREE -> Icons.Filled.Timer3
            TimerOption.TEN -> Icons.Filled.Timer10
        }
        TopActionIcon(
            icon = timerIcon,
            contentDescription = stringResource(R.string.cd_timer_mode),
            active = timerOption != TimerOption.OFF,
            onClick = onTimerClick,
            testTag = "btn_timer",
        )

        // Aspect Ratio Pill
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color(0x9E0D121B))
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
                .clickable(onClick = onAspectRatioClick)
                .padding(horizontal = 13.dp, vertical = 10.dp)
                .testTag("btn_aspect_ratio"),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = aspectRatio.label,
                color = Color.White,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
            )
        }

        TopActionIcon(
            icon = if (showGrid) Icons.Filled.GridOn else Icons.Filled.GridOff,
            contentDescription = stringResource(R.string.cd_grid_toggle),
            active = showGrid,
            onClick = onGridClick,
            testTag = "btn_grid",
        )

        // GPS Stamp Studio CTA Button
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(SunburstAmber.copy(alpha = 0.20f))
                .border(1.dp, SunburstAmber.copy(alpha = 0.72f), RoundedCornerShape(50))
                .clickable(onClick = onStampStudioClick)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("btn_stamp_studio"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Tune,
                contentDescription = stringResource(R.string.cd_stamp_studio),
                tint = SunburstAmber,
                modifier = Modifier.size(17.dp),
            )
            Text(
                text = "Stamp",
                color = SunburstAmber,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
private fun TopActionIcon(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (active) SunburstAmber.copy(alpha = 0.22f) else Color(0x9E0D121B))
            .border(
                1.dp,
                if (active) SunburstAmber.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.16f),
                CircleShape,
            )
            .testTag(testTag),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) SunburstAmber else Color.White,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun GpsStatusPill(
    uiState: GeoSnapUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val loc = uiState.location
    val statusColor = when {
        !loc.hasPermission -> SnapCoral
        loc.isLocated -> SignalEmerald
        else -> SunburstAmber
    }
    val statusIcon = when {
        !loc.hasPermission -> Icons.Filled.GpsOff
        loc.isLocated -> Icons.Filled.GpsFixed
        else -> Icons.Filled.GpsNotFixed
    }
    val statusText = when {
        !loc.hasPermission -> stringResource(R.string.gps_permission_needed)
        loc.isLocated -> "${loc.primaryPlaceTitle}  •  ${loc.formatAccuracy()}  •  ${loc.formatCompass()}"
        else -> stringResource(R.string.gps_searching)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(Color(0xA80B1018))
            .border(1.dp, statusColor.copy(alpha = 0.45f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("gps_status_pill"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Icon(
            imageVector = statusIcon,
            contentDescription = stringResource(R.string.cd_refresh_gps),
            tint = statusColor,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = statusText,
            color = Color.White,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = uiState.dateTime.timeFormatted,
            color = TelemetryCyan,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.5.sp,
        )
    }
}

@Composable
private fun FilterAtmosphereOverlay(filter: CameraFilter) {
    if (filter == CameraFilter.NORMAL) return
    Canvas(modifier = Modifier.fillMaxSize()) {
        if (filter.previewOverlayArgb != 0L) {
            val baseColor = Color(filter.previewOverlayArgb)
            drawRect(color = baseColor.copy(alpha = (baseColor.alpha * 0.9f).coerceIn(0f, 0.24f)))
        }
        if (filter.look.vignette > 0.01f) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Transparent,
                        Color.Black.copy(alpha = (filter.look.vignette * 0.65f).coerceIn(0f, 0.55f)),
                    ),
                    radius = size.minDimension * 0.85f,
                )
            )
        }
    }
}

@Composable
private fun CompositionGridOverlay() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val color = Color.White.copy(alpha = 0.28f)
        val stroke = 1.dp.toPx()
        drawLine(color, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), stroke)
        drawLine(color, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), stroke)
        drawLine(color, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), stroke)
        drawLine(color, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), stroke)
    }
}

@Composable
private fun ZoomSelectorBar(
    currentZoom: Float,
    maxZoom: Float,
    onSelectZoom: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val presets = buildList {
        add(1f)
        if (maxZoom >= 2f) add(2f)
        if (maxZoom >= 3f) add(3f)
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xAD0B1018))
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        presets.forEach { preset ->
            val selected = abs(currentZoom - preset) < 0.35f
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (selected) SunburstAmber else Color.Transparent)
                    .clickable { onSelectZoom(preset) }
                    .testTag("zoom_${preset.toInt()}x"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "${preset.toInt()}x",
                    color = if (selected) Color(0xFF140F00) else Color.White,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp,
                )
            }
        }
    }
}

@Composable
private fun BottomShutterDeck(
    latestPhoto: CapturedPhoto?,
    isCapturing: Boolean,
    isCameraReady: Boolean,
    isTimerRunning: Boolean,
    onGalleryClick: () -> Unit,
    onShutterClick: () -> Unit,
    onFlipCameraClick: () -> Unit,
) {
    val shutterScale by animateFloatAsState(
        targetValue = if (isCapturing) 0.87f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "shutterScale",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 30.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Gallery Thumbnail Button
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(ObsidianSurfaceElevated.copy(alpha = 0.88f))
                .border(
                    width = 1.5.dp,
                    color = if (latestPhoto != null) SunburstAmber else Color.White.copy(alpha = 0.24f),
                    shape = RoundedCornerShape(16.dp),
                )
                .clickable(onClick = onGalleryClick)
                .testTag("btn_open_gallery"),
            contentAlignment = Alignment.Center,
        ) {
            if (latestPhoto != null) {
                AsyncImage(
                    model = latestPhoto.uri,
                    contentDescription = stringResource(R.string.cd_open_gallery),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.PhotoLibrary,
                    contentDescription = stringResource(R.string.cd_open_gallery),
                    tint = Color.White,
                    modifier = Modifier.size(23.dp),
                )
            }
        }

        // Elegant Sculpted Dual-Ring Shutter Button
        Box(
            modifier = Modifier
                .size(82.dp)
                .scale(shutterScale)
                .clip(CircleShape)
                .background(Color(0x40000000))
                .border(
                    width = 3.5.dp,
                    brush = Brush.sweepGradient(
                        colors = if (isTimerRunning) {
                            listOf(SnapCoral, Color(0xFFFF9A9E), SnapCoral)
                        } else {
                            listOf(SunburstAmber, RoseHighlight, Color.White, SunburstAmber)
                        },
                    ),
                    shape = CircleShape,
                )
                .padding(6.dp)
                .clip(CircleShape)
                .background(
                    when {
                        isTimerRunning -> SnapCoral
                        !isCameraReady -> Color.White.copy(alpha = 0.45f)
                        else -> Color.White
                    }
                )
                .clickable(enabled = !isCapturing && isCameraReady, onClick = onShutterClick)
                .testTag("btn_shutter"),
            contentAlignment = Alignment.Center,
        ) {
            if (isCapturing) {
                CircularProgressIndicator(
                    color = ObsidianBlack,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(28.dp),
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = stringResource(R.string.cd_shutter),
                    tint = if (isTimerRunning) Color.White else ObsidianBlack.copy(alpha = 0.20f),
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        // Flip Front / Back Camera Button
        IconButton(
            onClick = onFlipCameraClick,
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(Color(0xA8111824))
                .border(1.5.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                .testTag("btn_flip_camera"),
        ) {
            Icon(
                imageVector = Icons.Filled.Cameraswitch,
                contentDescription = stringResource(R.string.cd_flip_camera),
                tint = Color.White,
                modifier = Modifier.size(25.dp),
            )
        }
    }
}

private fun FlashModeOption.toCameraXFlashMode(): Int = when (this) {
    FlashModeOption.OFF -> ImageCapture.FLASH_MODE_OFF
    FlashModeOption.AUTO -> ImageCapture.FLASH_MODE_AUTO
    FlashModeOption.ON -> ImageCapture.FLASH_MODE_ON
}
