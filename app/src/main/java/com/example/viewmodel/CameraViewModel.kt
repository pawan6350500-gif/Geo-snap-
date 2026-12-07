package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.camera.core.ImageProxy
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.camera.PhotoStamper
import com.example.data.LocationTracker
import com.example.data.MediaStoreRepository
import com.example.data.SettingsRepository
import com.example.model.AspectRatioMode
import com.example.model.BeautyPreset
import com.example.model.BeautySettings
import com.example.model.CameraFilter
import com.example.model.CapturedPhoto
import com.example.model.FlashModeOption
import com.example.model.LiveDateTime
import com.example.model.LocationData
import com.example.model.SnapFrameStyle
import com.example.model.StampConfig
import com.example.model.StampPosition
import com.example.model.StampTemplate
import com.example.model.TimerOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class GeoSnapUiState(
    val location: LocationData = LocationData(),
    val dateTime: LiveDateTime = LiveDateTime(),
    val stampConfig: StampConfig = StampConfig(),
    val selectedFilter: CameraFilter = CameraFilter.PORCELAIN_DOLL,
    val beautySettings: BeautySettings = BeautySettings(),
    val aspectRatio: AspectRatioMode = AspectRatioMode.RATIO_4_3,
    val flashMode: FlashModeOption = FlashModeOption.OFF,
    val timerOption: TimerOption = TimerOption.OFF,
    val isFrontCamera: Boolean = false,
    val zoomRatio: Float = 1f,
    val minZoomRatio: Float = 1f,
    val maxZoomRatio: Float = 5f,
    val countdownSeconds: Int = 0,
    val isCapturing: Boolean = false,
    val showShutterFlash: Boolean = false,
    val showStampSheet: Boolean = false,
    val showGallery: Boolean = false,
    val selectedGalleryPhoto: CapturedPhoto? = null,
    val lastSavedPhoto: CapturedPhoto? = null,
    val galleryPhotos: List<CapturedPhoto> = emptyList(),
    val statusBannerMessage: String? = null,
)

class CameraViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val locationTracker = LocationTracker(application)
    private val mediaStoreRepository = MediaStoreRepository(application)

    private val liveClock = MutableStateFlow(buildLiveDateTime(false))
    private val transientState = MutableStateFlow(TransientCameraState())

    private var timerJob: Job? = null
    private var bannerJob: Job? = null

    private data class TransientCameraState(
        val isFrontCamera: Boolean = false,
        val zoomRatio: Float = 1f,
        val minZoomRatio: Float = 1f,
        val maxZoomRatio: Float = 5f,
        val countdownSeconds: Int = 0,
        val isCapturing: Boolean = false,
        val showShutterFlash: Boolean = false,
        val showStampSheet: Boolean = false,
        val showGallery: Boolean = false,
        val selectedGalleryPhoto: CapturedPhoto? = null,
        val lastSavedPhoto: CapturedPhoto? = null,
        val galleryPhotos: List<CapturedPhoto> = emptyList(),
        val statusBannerMessage: String? = null,
    )

    val uiState: StateFlow<GeoSnapUiState> = combine(
        locationTracker.locationData,
        liveClock,
        settingsRepository.settingsFlow,
        transientState,
    ) { location, clock, persisted, transient ->
        GeoSnapUiState(
            location = location,
            dateTime = clock,
            stampConfig = persisted.stampConfig,
            selectedFilter = persisted.selectedFilter,
            beautySettings = persisted.beautySettings,
            aspectRatio = persisted.aspectRatio,
            flashMode = persisted.flashMode,
            timerOption = persisted.timerOption,
            isFrontCamera = transient.isFrontCamera,
            zoomRatio = transient.zoomRatio,
            minZoomRatio = transient.minZoomRatio,
            maxZoomRatio = transient.maxZoomRatio,
            countdownSeconds = transient.countdownSeconds,
            isCapturing = transient.isCapturing,
            showShutterFlash = transient.showShutterFlash,
            showStampSheet = transient.showStampSheet,
            showGallery = transient.showGallery,
            selectedGalleryPhoto = transient.selectedGalleryPhoto,
            lastSavedPhoto = transient.lastSavedPhoto,
            galleryPhotos = transient.galleryPhotos,
            statusBannerMessage = transient.statusBannerMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = GeoSnapUiState(dateTime = buildLiveDateTime(false)),
    )

    init {
        startClockTicker()
        refreshGallery()
    }

    private fun startClockTicker() {
        viewModelScope.launch {
            while (isActive) {
                val use24h = uiState.value.stampConfig.use24HourFormat
                liveClock.value = buildLiveDateTime(use24h)
                delay(1_000L)
            }
        }
    }

    private fun buildLiveDateTime(use24Hour: Boolean): LiveDateTime {
        val now = System.currentTimeMillis()
        val dateObj = Date(now)
        val dateFmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(dateObj)
        val dayFmt = SimpleDateFormat("EEEE", Locale.getDefault()).format(dateObj)
        val timePattern = if (use24Hour) "HH:mm:ss" else "hh:mm:ss a"
        val timeFmt = SimpleDateFormat(timePattern, Locale.getDefault()).format(dateObj)
        return LiveDateTime(
            dateFormatted = dateFmt,
            dayOfWeek = dayFmt,
            timeFormatted = timeFmt,
            fullStampLine = "$dayFmt, $dateFmt • $timeFmt",
            timestampMillis = now,
        )
    }

    fun startLocationTracking() {
        locationTracker.start()
    }

    fun stopLocationTracking() {
        locationTracker.stop()
    }

    fun refreshLocation() {
        locationTracker.refreshNow()
        showBanner("Refreshing GPS fix…")
    }

    fun selectFilter(filter: CameraFilter) {
        viewModelScope.launch { settingsRepository.updateFilter(filter) }
    }

    fun toggleBeautyEnabled() {
        val current = uiState.value.beautySettings
        val next = current.copy(enabled = !current.enabled)
        viewModelScope.launch { settingsRepository.updateBeautySettings(next) }
    }

    fun selectBeautyPreset(preset: BeautyPreset) {
        viewModelScope.launch { settingsRepository.updateBeautySettings(preset.settings) }
    }

    fun updateBeautySmoothness(value: Float) {
        val current = uiState.value.beautySettings
        val next = current.copy(enabled = true, smoothness = value.coerceIn(0f, 1f))
        viewModelScope.launch { settingsRepository.updateBeautySettings(next) }
    }

    fun updateBeautyFairness(value: Float) {
        val current = uiState.value.beautySettings
        val next = current.copy(enabled = true, fairness = value.coerceIn(0f, 1f))
        viewModelScope.launch { settingsRepository.updateBeautySettings(next) }
    }

    fun updateBeautyFaceSlim(value: Float) {
        val current = uiState.value.beautySettings
        val next = current.copy(enabled = true, faceSlim = value.coerceIn(0f, 1f))
        viewModelScope.launch { settingsRepository.updateBeautySettings(next) }
    }

    fun updateBeautyEyeEnlarge(value: Float) {
        val current = uiState.value.beautySettings
        val next = current.copy(enabled = true, eyeEnlarge = value.coerceIn(0f, 1f))
        viewModelScope.launch { settingsRepository.updateBeautySettings(next) }
    }

    fun updateBeautyLipTint(value: Float) {
        val current = uiState.value.beautySettings
        val next = current.copy(enabled = true, lipTint = value.coerceIn(0f, 1f))
        viewModelScope.launch { settingsRepository.updateBeautySettings(next) }
    }

    fun selectFrameStyle(frame: SnapFrameStyle) {
        updateStampConfig { copy(frameStyle = frame) }
    }

    fun selectTemplate(template: StampTemplate) {
        updateStampConfig { copy(template = template) }
    }

    fun setStampPosition(position: StampPosition) {
        updateStampConfig { copy(position = position) }
    }

    fun toggleShowAddress(enabled: Boolean) = updateStampConfig { copy(showAddress = enabled) }
    fun toggleShowCoordinates(enabled: Boolean) = updateStampConfig { copy(showCoordinates = enabled) }
    fun toggleShowDateTime(enabled: Boolean) = updateStampConfig { copy(showDateTime = enabled) }
    fun toggleShowTelemetry(enabled: Boolean) = updateStampConfig { copy(showTelemetry = enabled) }
    fun toggleShowMapBadge(enabled: Boolean) = updateStampConfig { copy(showMapBadge = enabled) }

    fun toggle24HourFormat(enabled: Boolean) {
        updateStampConfig { copy(use24HourFormat = enabled) }
        liveClock.value = buildLiveDateTime(enabled)
    }

    fun updateCustomTag(tag: String) {
        updateStampConfig { copy(customTag = tag.take(40)) }
    }

    fun toggleGrid() {
        updateStampConfig { copy(showGrid = !showGrid) }
    }

    private fun updateStampConfig(transform: StampConfig.() -> StampConfig) {
        val updated = uiState.value.stampConfig.transform()
        viewModelScope.launch { settingsRepository.updateStampConfig(updated) }
    }

    fun cycleFlashMode() {
        val next = when (uiState.value.flashMode) {
            FlashModeOption.AUTO -> FlashModeOption.ON
            FlashModeOption.ON -> FlashModeOption.OFF
            FlashModeOption.OFF -> FlashModeOption.AUTO
        }
        viewModelScope.launch { settingsRepository.updateFlashMode(next) }
    }

    fun cycleTimer() {
        val next = when (uiState.value.timerOption) {
            TimerOption.OFF -> TimerOption.THREE
            TimerOption.THREE -> TimerOption.TEN
            TimerOption.TEN -> TimerOption.OFF
        }
        viewModelScope.launch { settingsRepository.updateTimer(next) }
    }

    fun cycleAspectRatio() {
        val next = when (uiState.value.aspectRatio) {
            AspectRatioMode.RATIO_4_3 -> AspectRatioMode.RATIO_16_9
            AspectRatioMode.RATIO_16_9 -> AspectRatioMode.RATIO_1_1
            AspectRatioMode.RATIO_1_1 -> AspectRatioMode.RATIO_4_3
        }
        viewModelScope.launch { settingsRepository.updateAspectRatio(next) }
    }

    fun toggleCameraLens() {
        transientState.update { it.copy(isFrontCamera = !it.isFrontCamera, zoomRatio = 1f) }
    }

    fun updateZoomBounds(minZoom: Float, maxZoom: Float) {
        transientState.update {
            it.copy(
                minZoomRatio = minZoom.coerceAtLeast(0.5f),
                maxZoomRatio = maxZoom.coerceAtLeast(1f).coerceAtMost(8f),
            )
        }
    }

    fun setZoomRatio(zoom: Float) {
        transientState.update { state ->
            state.copy(zoomRatio = zoom.coerceIn(state.minZoomRatio, state.maxZoomRatio))
        }
    }

    fun setStampSheetVisible(visible: Boolean) {
        transientState.update { it.copy(showStampSheet = visible) }
    }

    fun openGallery() {
        refreshGallery()
        transientState.update { it.copy(showGallery = true, selectedGalleryPhoto = null) }
    }

    fun closeGallery() {
        transientState.update { it.copy(showGallery = false, selectedGalleryPhoto = null) }
    }

    fun selectGalleryPhoto(photo: CapturedPhoto?) {
        transientState.update { it.copy(selectedGalleryPhoto = photo) }
    }

    fun openPhotoInGallery(photo: CapturedPhoto) {
        refreshGallery()
        transientState.update {
            it.copy(
                showGallery = true,
                selectedGalleryPhoto = photo,
                statusBannerMessage = null,
            )
        }
    }

    fun triggerCaptureWithTimer(onReadyToShoot: () -> Unit) {
        val state = uiState.value
        if (state.isCapturing) return
        if (state.countdownSeconds > 0) {
            timerJob?.cancel()
            transientState.update { it.copy(countdownSeconds = 0) }
            return
        }

        val delaySec = state.timerOption.seconds
        if (delaySec <= 0) {
            onReadyToShoot()
        } else {
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                for (sec in delaySec downTo 1) {
                    transientState.update { it.copy(countdownSeconds = sec) }
                    delay(1_000L)
                }
                transientState.update { it.copy(countdownSeconds = 0) }
                onReadyToShoot()
            }
        }
    }

    fun beginCapture() {
        transientState.update {
            it.copy(
                isCapturing = true,
                showShutterFlash = true,
                lastSavedPhoto = null,
            )
        }
        viewModelScope.launch {
            delay(140L)
            transientState.update { it.copy(showShutterFlash = false) }
        }
    }

    fun processAndSaveCapturedImage(imageProxy: ImageProxy) {
        val snapshot = uiState.value
        val captureTime = buildLiveDateTime(snapshot.stampConfig.use24HourFormat)

        viewModelScope.launch {
            val savedPhoto = try {
                withContext(Dispatchers.Default) {
                    val bitmap = PhotoStamper.processImageProxy(
                        context = getApplication(),
                        imageProxy = imageProxy,
                        isFrontCamera = snapshot.isFrontCamera,
                        aspectRatio = snapshot.aspectRatio,
                        filter = snapshot.selectedFilter,
                        beautySettings = snapshot.beautySettings,
                        stampConfig = snapshot.stampConfig,
                        location = snapshot.location,
                        dateTime = captureTime,
                    )
                    try {
                        mediaStoreRepository.saveStampedPhoto(
                            bitmap = bitmap,
                            location = snapshot.location,
                            timestampMillis = captureTime.timestampMillis,
                        )
                    } finally {
                        if (!bitmap.isRecycled) {
                            bitmap.recycle()
                        }
                    }
                }
            } catch (_: Throwable) {
                null
            } finally {
                runCatching { imageProxy.close() }
            }

            transientState.update { current ->
                val updatedPhotos = if (savedPhoto != null) {
                    listOf(savedPhoto) + current.galleryPhotos.filterNot { it.id == savedPhoto.id }
                } else {
                    current.galleryPhotos
                }
                current.copy(
                    isCapturing = false,
                    showShutterFlash = false,
                    lastSavedPhoto = savedPhoto,
                    galleryPhotos = updatedPhotos,
                )
            }

            if (savedPhoto != null) {
                showBanner("Saved to Gallery (DCIM/GeoSnap)")
            } else {
                showBanner("Could not save photo. Try again.")
            }
        }
    }

    fun onCaptureFailed(message: String) {
        transientState.update {
            it.copy(
                isCapturing = false,
                showShutterFlash = false,
                lastSavedPhoto = null,
            )
        }
        showBanner(message)
    }

    fun refreshGallery() {
        viewModelScope.launch {
            val loaded = mediaStoreRepository.loadGeoSnapPhotos()
            transientState.update { it.copy(galleryPhotos = loaded) }
        }
    }

    fun deletePhoto(uri: Uri) {
        viewModelScope.launch {
            val deleted = mediaStoreRepository.deletePhoto(uri)
            if (deleted) {
                transientState.update { current ->
                    val remaining = current.galleryPhotos.filterNot { it.uri == uri }
                    val nextSelected = if (current.selectedGalleryPhoto?.uri == uri) null else current.selectedGalleryPhoto
                    current.copy(
                        galleryPhotos = remaining,
                        selectedGalleryPhoto = nextSelected,
                    )
                }
                showBanner("Photo deleted")
            } else {
                showBanner("Unable to delete photo")
            }
        }
    }

    private fun showBanner(message: String) {
        bannerJob?.cancel()
        transientState.update { it.copy(statusBannerMessage = message) }
        bannerJob = viewModelScope.launch {
            delay(2_400L)
            transientState.update { it.copy(statusBannerMessage = null) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        locationTracker.release()
    }
}
