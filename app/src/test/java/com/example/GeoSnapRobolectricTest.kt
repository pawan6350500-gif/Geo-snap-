package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import android.graphics.Canvas
import com.example.camera.ActiveShaderParams
import com.example.camera.FaceArLensRenderer
import com.example.camera.PhotoBeautyProcessor
import com.example.camera.PhotoStamper
import com.example.data.SettingsRepository
import com.example.model.ArFaceLens
import com.example.model.AspectRatioMode
import com.example.model.BeautyPreset
import com.example.model.BeautySettings
import com.example.model.CameraFilter
import com.example.model.CapturedPhoto
import com.example.model.FlashModeOption
import com.example.model.LiveDateTime
import com.example.model.LocationData
import com.example.model.NormalizedFaceData
import com.example.model.SnapFrameStyle
import com.example.model.StampConfig
import com.example.model.StampPosition
import com.example.model.StampTemplate
import com.example.model.TimerOption
import com.example.ui.components.FilterAndFrameCarousel
import com.example.ui.components.LiveStampOverlay
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.PermissionOnboardingScreen
import com.example.ui.theme.GeoSnapTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GeoSnapRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private val sampleLocation = LocationData(
        latitude = 26.91243,
        longitude = 75.78727,
        altitudeMeters = 431.0,
        accuracyMeters = 6.0f,
        compassDegrees = 45.0f,
        compassCardinal = "NE",
        streetLine = "MI Road, Panch Batti",
        city = "Jaipur",
        state = "Rajasthan",
        country = "India",
        postalCode = "302001",
        fullAddress = "MI Road, Panch Batti, Jaipur, Rajasthan 302001, India",
        isLocated = true,
        isSearching = false,
        hasPermission = true,
    )

    private val sampleDateTime = LiveDateTime(
        dateFormatted = "01 Dec 2026",
        dayOfWeek = "Tuesday",
        timeFormatted = "09:30:15 PM",
        fullStampLine = "Tuesday, 01 Dec 2026 • 09:30:15 PM",
        timestampMillis = 1796189415000L,
    )

    @Test
    fun `location formatting covers north south east west and fallbacks`() {
        assertEquals("26.91243° N", sampleLocation.formatLat())
        assertEquals("75.78727° E", sampleLocation.formatLon())
        assertEquals("Jaipur, Rajasthan", sampleLocation.primaryPlaceTitle)
        assertEquals("431m", sampleLocation.formatAltitude())
        assertEquals("045° NE", sampleLocation.formatCompass())
        assertEquals("±6m", sampleLocation.formatAccuracy())

        val southernWestern = LocationData(
            latitude = -33.86882,
            longitude = -151.20929,
            compassDegrees = -10f,
            compassCardinal = "N",
            isLocated = true,
            hasPermission = true,
        )
        assertEquals("33.86882° S", southernWestern.formatLat())
        assertEquals("151.20929° W", southernWestern.formatLon())
        assertEquals("350° N", southernWestern.formatCompass())

        val noPermission = LocationData(hasPermission = false, isLocated = false)
        assertEquals("GPS Off", noPermission.primaryPlaceTitle)
    }

    @Test
    fun `all 19 Snapchat-style face lenses produce valid clamped shader params`() {
        assertEquals(19, CameraFilter.entries.size)
        val beauty = BeautySettings(enabled = true, smoothness = 0.7f, fairness = 0.6f, faceSlim = 0.5f, eyeEnlarge = 0.4f, lipTint = 0.5f)
        for (filter in CameraFilter.entries) {
            val params = ActiveShaderParams.from(filter, beauty)
            assertTrue("Smooth out of bounds for ${filter.name}", params.smooth in 0f..1f)
            assertTrue("Whiten out of bounds for ${filter.name}", params.whiten in 0f..1f)
            assertTrue("FaceSlim out of bounds for ${filter.name}", params.faceSlim in 0f..1f)
            assertTrue("EyeEnlarge out of bounds for ${filter.name}", params.eyeEnlarge in 0f..1f)
            assertTrue("LipTint out of bounds for ${filter.name}", params.lipTint in 0f..0.95f)
            assertTrue("Grayscale out of bounds for ${filter.name}", params.grayscale in 0f..1f)
            assertTrue("OilPaint out of bounds for ${filter.name}", params.oilPaint in 0f..1f)
        }
        assertEquals(1f, CameraFilter.STUDIO_BW.look.grayscale, 0.001f)
        assertEquals(1f, CameraFilter.OIL_PAINT.look.oilPaint, 0.001f)
    }

    @Test
    fun `photo beauty processor applies face liquify warp, porcelain whitening, lip tint, and all AR lenses`() {
        val portrait = Bitmap.createBitmap(240, 320, Bitmap.Config.ARGB_8888)
        portrait.eraseColor(Color.rgb(190, 140, 112)) // realistic wheatish skin tone

        val trackedFace = NormalizedFaceData(
            hasFace = true,
            faceCenterX = 0.50f,
            faceCenterY = 0.46f,
            faceWidth = 0.46f,
            faceHeight = 0.42f,
            headRollDeg = 4f,
            leftEyeX = 0.40f,
            leftEyeY = 0.40f,
            rightEyeX = 0.60f,
            rightEyeY = 0.40f,
            noseTipX = 0.50f,
            noseTipY = 0.48f,
            mouthCenterX = 0.50f,
            mouthCenterY = 0.57f,
            mouthWidth = 0.16f,
            mouthHeight = 0.055f,
            leftCheekX = 0.36f,
            leftCheekY = 0.50f,
            rightCheekX = 0.64f,
            rightCheekY = 0.50f,
            leftJawX = 0.30f,
            leftJawY = 0.56f,
            rightJawX = 0.70f,
            rightJawY = 0.56f,
            chinX = 0.50f,
            chinY = 0.66f,
            foreheadX = 0.50f,
            foreheadY = 0.27f,
        )

        val porcelainOut = PhotoBeautyProcessor.applyBeautyAndFilter(
            source = portrait,
            filter = CameraFilter.SNOW_WHITE,
            beauty = BeautyPreset.GLAM.settings,
            detectedFace = trackedFace,
        )
        val fairPx = porcelainOut.getPixel(120, 145)
        val origPx = portrait.getPixel(120, 145)
        // Porcelain whitening must noticeably brighten & fair-tone the face skin
        assertTrue(Color.red(fairPx) > Color.red(origPx) + 15)
        assertTrue(Color.green(fairPx) > Color.green(origPx) + 15)
        assertTrue(Color.blue(fairPx) > Color.blue(origPx) + 15)
        porcelainOut.recycle()

        val bwOut = PhotoBeautyProcessor.applyBeautyAndFilter(
            source = portrait,
            filter = CameraFilter.STUDIO_BW,
            beauty = BeautyPreset.NATURAL.settings,
            detectedFace = trackedFace,
        )
        val centerBw = bwOut.getPixel(120, 145)
        assertTrue(abs(Color.red(centerBw) - Color.green(centerBw)) <= 2)
        assertTrue(abs(Color.green(centerBw) - Color.blue(centerBw)) <= 2)
        bwOut.recycle()

        // Verify Oil Paint brushstroke pass renders cleanly
        val oilOut = PhotoBeautyProcessor.applyBeautyAndFilter(
            source = portrait,
            filter = CameraFilter.OIL_PAINT,
            beauty = BeautyPreset.NATURAL.settings,
            detectedFace = trackedFace,
        )
        assertEquals(240, oilOut.width)
        assertEquals(320, oilOut.height)
        oilOut.recycle()

        // Render every AR Face Lens (including Dog, Fire Eyes, Mustache, Boss Hat) without error
        for (lens in ArFaceLens.entries) {
            val arBmp = Bitmap.createBitmap(240, 320, Bitmap.Config.ARGB_8888)
            FaceArLensRenderer.drawArLens(Canvas(arBmp), 240f, 320f, trackedFace, lens, animPhase = 0.35f)
            arBmp.recycle()
        }
        portrait.recycle()
    }

    @Test
    fun `photo stamper downscales oversized images and crops all aspect ratios accurately`() {
        val oversized = Bitmap.createBitmap(3000, 4000, Bitmap.Config.ARGB_8888)
        oversized.eraseColor(Color.rgb(40, 120, 200))

        for (ratio in AspectRatioMode.entries) {
            val stamped = PhotoStamper.processBitmap(
                context = context,
                sourceBitmap = oversized,
                recycleSource = false,
                aspectRatio = ratio,
                filter = CameraFilter.GOLDEN,
                stampConfig = StampConfig(
                    template = StampTemplate.GEO_CARD,
                    frameStyle = SnapFrameStyle.NONE,
                ),
                location = sampleLocation,
                dateTime = sampleDateTime,
            )

            assertTrue("Long edge must be capped <= 2048px", maxOf(stamped.width, stamped.height) <= 2048)
            val actualRatio = stamped.width.toFloat() / stamped.height.toFloat()
            val expectedRatio = ratio.ratioWidth.toFloat() / ratio.ratioHeight.toFloat()
            assertTrue(
                "Aspect ratio mismatch for ${ratio.label}: actual=$actualRatio expected=$expectedRatio",
                abs(actualRatio - expectedRatio) < 0.03f,
            )
            stamped.recycle()
        }
        oversized.recycle()
    }

    @Test
    fun `photo stamper renders every filter, frame, and GPS stamp template without errors`() {
        val source = Bitmap.createBitmap(600, 800, Bitmap.Config.ARGB_8888)
        source.eraseColor(Color.rgb(80, 130, 180))

        // Verify all 12 filters
        for (filter in CameraFilter.entries) {
            val out = PhotoStamper.processBitmap(
                context = context,
                sourceBitmap = source,
                recycleSource = false,
                aspectRatio = AspectRatioMode.RATIO_4_3,
                filter = filter,
                stampConfig = StampConfig(template = StampTemplate.GEO_CARD),
                location = sampleLocation,
                dateTime = sampleDateTime,
            )
            assertEquals(600, out.width)
            assertEquals(800, out.height)
            out.recycle()
        }

        // Verify all 6 stamp templates x Top/Bottom positions + custom note
        for (template in StampTemplate.entries) {
            for (pos in StampPosition.entries) {
                val out = PhotoStamper.processBitmap(
                    context = context,
                    sourceBitmap = source,
                    recycleSource = false,
                    aspectRatio = AspectRatioMode.RATIO_4_3,
                    filter = CameraFilter.PARIS,
                    stampConfig = StampConfig(
                        template = template,
                        position = pos,
                        customTag = "Field Check",
                    ),
                    location = sampleLocation,
                    dateTime = sampleDateTime,
                )
                assertTrue(out.width > 0 && out.height > 0)
                out.recycle()
            }
        }

        // Verify all 5 creative Snap frames
        for (frame in SnapFrameStyle.entries) {
            val out = PhotoStamper.processBitmap(
                context = context,
                sourceBitmap = source,
                recycleSource = false,
                aspectRatio = AspectRatioMode.RATIO_4_3,
                filter = CameraFilter.SNAP_GLAM,
                stampConfig = StampConfig(
                    template = StampTemplate.SNAP_GEO,
                    frameStyle = frame,
                ),
                location = sampleLocation,
                dateTime = sampleDateTime,
            )
            assertTrue(out.width > 0 && out.height > 0)
            out.recycle()
        }
        source.recycle()
    }

    @Test
    fun `settings repository persists filter, beauty, flash, timer, aspect ratio and stamp config`() = runBlocking {
        val repo = SettingsRepository(context)
        val initial = repo.settingsFlow.first()
        assertEquals(FlashModeOption.OFF, initial.flashMode)

        repo.updateFilter(CameraFilter.PARIS)
        repo.updateBeautySettings(BeautyPreset.GLAM.settings)
        repo.updateAspectRatio(AspectRatioMode.RATIO_16_9)
        repo.updateFlashMode(FlashModeOption.ON)
        repo.updateTimer(TimerOption.THREE)
        repo.updateStampConfig(
            StampConfig(
                template = StampTemplate.FIELD_PRO,
                position = StampPosition.TOP,
                frameStyle = SnapFrameStyle.VHS_98,
                use24HourFormat = true,
                customTag = "Site Visit",
                showGrid = true,
            )
        )

        val updated = repo.settingsFlow.first()
        assertEquals(CameraFilter.PARIS, updated.selectedFilter)
        assertTrue(updated.beautySettings.enabled)
        assertEquals(BeautyPreset.GLAM.settings.smoothness, updated.beautySettings.smoothness, 0.001f)
        assertEquals(BeautyPreset.GLAM.settings.fairness, updated.beautySettings.fairness, 0.001f)
        assertEquals(BeautyPreset.GLAM.settings.faceSlim, updated.beautySettings.faceSlim, 0.001f)
        assertEquals(AspectRatioMode.RATIO_16_9, updated.aspectRatio)
        assertEquals(FlashModeOption.ON, updated.flashMode)
        assertEquals(TimerOption.THREE, updated.timerOption)
        assertEquals(StampTemplate.FIELD_PRO, updated.stampConfig.template)
        assertEquals(StampPosition.TOP, updated.stampConfig.position)
        assertEquals(SnapFrameStyle.VHS_98, updated.stampConfig.frameStyle)
        assertTrue(updated.stampConfig.use24HourFormat)
        assertEquals("Site Visit", updated.stampConfig.customTag)
        assertTrue(updated.stampConfig.showGrid)
    }

    @Test
    fun `cuj onboarding permission screen renders and fires grant and settings actions`() {
        var requested = false
        var openedSettings = false

        composeTestRule.setContent {
            GeoSnapTheme {
                PermissionOnboardingScreen(
                    wasPreviouslyDenied = true,
                    onRequestPermissions = { requested = true },
                    onOpenSettings = { openedSettings = true },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("grant_permissions_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("open_settings_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        assertTrue(requested)
        assertTrue(openedSettings)
    }

    @Test
    fun `cuj filter, face beauty, and snap frame carousel switches tabs and selects items`() {
        var pickedFilter = CameraFilter.NORMAL
        var pickedFrame = SnapFrameStyle.NONE
        var pickedBeautyPreset: BeautyPreset? = null

        composeTestRule.setContent {
            GeoSnapTheme {
                FilterAndFrameCarousel(
                    selectedFilter = pickedFilter,
                    selectedFrame = pickedFrame,
                    onFilterSelected = { pickedFilter = it },
                    onFrameSelected = { pickedFrame = it },
                    onBeautyPresetSelected = { pickedBeautyPreset = it },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("filter_dog_filter").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(CameraFilter.DOG_FILTER, pickedFilter)

        composeTestRule.onNodeWithTag("tab_beauty").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tool_beauty_slim").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("beauty_preset_glam").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(BeautyPreset.GLAM, pickedBeautyPreset)

        composeTestRule.onNodeWithTag("tab_frames").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("frame_vhs_98").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(SnapFrameStyle.VHS_98, pickedFrame)
    }

    @Test
    fun `cuj live GPS stamp overlay displays city, coordinates, and live date time`() {
        composeTestRule.setContent {
            GeoSnapTheme {
                LiveStampOverlay(
                    config = StampConfig(template = StampTemplate.GEO_CARD),
                    location = sampleLocation,
                    dateTime = sampleDateTime,
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Jaipur, Rajasthan", substring = false).assertIsDisplayed()
        composeTestRule.onNodeWithText("MI Road, Panch Batti", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("26.91243° N", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("01 Dec 2026", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("09:30:15 PM", substring = true).assertIsDisplayed()
    }

    @Test
    fun `cuj empty gallery shows empty state and navigates back to camera`() {
        var returnedToCamera = false

        composeTestRule.setContent {
            GeoSnapTheme {
                GalleryScreen(
                    photos = emptyList(),
                    selectedPhoto = null,
                    onSelectPhoto = {},
                    onDeletePhoto = {},
                    onBack = { returnedToCamera = true },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("empty_gallery_take_photo_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertTrue(returnedToCamera)
    }

    @Test
    fun `cuj gallery detail actions including share, open in gallery, and delete confirmation`() {
        val samplePhoto = CapturedPhoto(
            id = 42L,
            uri = Uri.parse("content://media/external/images/media/42"),
            displayName = "GEOSNAP_20261201_213015.jpg",
            dateTakenMillis = sampleDateTime.timestampMillis,
            sizeBytes = 245_000L,
        )
        var deletedPhoto: CapturedPhoto? = null
        var backedOut = false

        composeTestRule.setContent {
            GeoSnapTheme {
                GalleryScreen(
                    photos = listOf(samplePhoto),
                    selectedPhoto = samplePhoto,
                    onSelectPhoto = {},
                    onDeletePhoto = { deletedPhoto = it },
                    onBack = { backedOut = true },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("photo_detail_share").assertIsDisplayed()
        composeTestRule.onNodeWithTag("photo_detail_open_gallery").assertIsDisplayed()
        composeTestRule.onNodeWithTag("photo_detail_delete").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("confirm_delete_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        assertEquals(samplePhoto, deletedPhoto)
        assertFalse(backedOut)
    }
}
