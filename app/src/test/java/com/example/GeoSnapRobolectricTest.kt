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
import com.example.camera.PhotoStamper
import com.example.data.SettingsRepository
import com.example.model.AspectRatioMode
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
    fun `all 12 camera filters have valid 20-value ColorMatrix arrays`() {
        assertEquals(12, CameraFilter.entries.size)
        for (filter in CameraFilter.entries) {
            assertEquals(
                "Filter ${filter.name} should have 20 ColorMatrix entries",
                20,
                filter.colorMatrix.size,
            )
        }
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
                    filter = CameraFilter.VIVID,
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
                filter = CameraFilter.CYBER_NEON,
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
    fun `settings repository persists filter, flash, timer, aspect ratio and stamp config`() = runBlocking {
        val repo = SettingsRepository(context)
        val initial = repo.settingsFlow.first()
        assertEquals(FlashModeOption.OFF, initial.flashMode)

        repo.updateFilter(CameraFilter.CYBER_NEON)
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
        assertEquals(CameraFilter.CYBER_NEON, updated.selectedFilter)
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
    fun `cuj filter and snap frame carousel switches tabs and selects items`() {
        var pickedFilter = CameraFilter.NORMAL
        var pickedFrame = SnapFrameStyle.NONE

        composeTestRule.setContent {
            GeoSnapTheme {
                FilterAndFrameCarousel(
                    selectedFilter = pickedFilter,
                    selectedFrame = pickedFrame,
                    onFilterSelected = { pickedFilter = it },
                    onFrameSelected = { pickedFrame = it },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("filter_golden").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(CameraFilter.GOLDEN, pickedFilter)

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
