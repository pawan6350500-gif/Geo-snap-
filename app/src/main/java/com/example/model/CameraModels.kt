package com.example.model

import android.net.Uri
import androidx.compose.ui.graphics.Color
import java.util.Locale

data class LocationData(
    val latitude: Double? = null,
    val longitude: Double? = null,
    val altitudeMeters: Double? = null,
    val accuracyMeters: Float? = null,
    val compassDegrees: Float? = null,
    val compassCardinal: String = "N",
    val streetLine: String = "",
    val city: String = "",
    val state: String = "",
    val country: String = "",
    val postalCode: String = "",
    val fullAddress: String = "",
    val isLocated: Boolean = false,
    val isSearching: Boolean = true,
    val hasPermission: Boolean = false,
) {
    val primaryPlaceTitle: String
        get() = when {
            city.isNotBlank() && state.isNotBlank() -> "$city, $state"
            city.isNotBlank() && country.isNotBlank() -> "$city, $country"
            city.isNotBlank() -> city
            state.isNotBlank() -> state
            fullAddress.isNotBlank() -> fullAddress.substringBefore(",")
            isLocated -> formatCoordinatesShort()
            !hasPermission -> "GPS Off"
            else -> "Locating GPS…"
        }

    val detailedAddressLine: String
        get() = when {
            fullAddress.isNotBlank() -> fullAddress
            streetLine.isNotBlank() -> listOf(streetLine, city, state, country)
                .filter { it.isNotBlank() }
                .joinToString(", ")
            isLocated -> "Lat ${formatLat()} • Lon ${formatLon()}"
            !hasPermission -> "Enable location permission for live address"
            else -> "Acquiring satellite fix…"
        }

    fun formatLat(): String = latitude?.let {
        val dir = if (it >= 0) "N" else "S"
        String.format(Locale.US, "%.5f° %s", kotlin.math.abs(it), dir)
    } ?: "--.-----°"

    fun formatLon(): String = longitude?.let {
        val dir = if (it >= 0) "E" else "W"
        String.format(Locale.US, "%.5f° %s", kotlin.math.abs(it), dir)
    } ?: "--.-----°"

    fun formatCoordinatesShort(): String = if (latitude != null && longitude != null) {
        String.format(Locale.US, "%.5f, %.5f", latitude, longitude)
    } else {
        "Waiting for GPS"
    }

    fun formatAltitude(): String = altitudeMeters?.let {
        String.format(Locale.US, "%.0fm", it)
    } ?: "--m"

    fun formatCompass(): String = compassDegrees?.let {
        String.format(Locale.US, "%03.0f° %s", ((it % 360f) + 360f) % 360f, compassCardinal)
    } ?: "---°"

    fun formatAccuracy(): String = accuracyMeters?.let {
        String.format(Locale.US, "±%.0fm", it)
    } ?: "±--m"
}

enum class CameraFilter(
    val displayName: String,
    val swatchStart: Color,
    val swatchEnd: Color,
    val colorMatrix: FloatArray,
    val previewOverlayArgb: Long,
    val vignetteStrength: Float,
) {
    NORMAL(
        displayName = "Original",
        swatchStart = Color(0xFF475569),
        swatchEnd = Color(0xFF94A3B8),
        colorMatrix = floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        ),
        previewOverlayArgb = 0x00000000L,
        vignetteStrength = 0f,
    ),
    GOLDEN(
        displayName = "Golden",
        swatchStart = Color(0xFFFFB800),
        swatchEnd = Color(0xFFFF6B35),
        colorMatrix = floatArrayOf(
            1.22f, 0.06f, 0f, 0f, 14f,
            0.03f, 1.08f, 0f, 0f, 6f,
            0f, 0f, 0.82f, 0f, -8f,
            0f, 0f, 0f, 1f, 0f,
        ),
        previewOverlayArgb = 0x26FF9E2C,
        vignetteStrength = 0.22f,
    ),
    VIVID(
        displayName = "Vivid",
        swatchStart = Color(0xFF00E5FF),
        swatchEnd = Color(0xFFFF3D81),
        colorMatrix = floatArrayOf(
            1.32f, -0.14f, -0.14f, 0f, 4f,
            -0.14f, 1.32f, -0.14f, 0f, 4f,
            -0.14f, -0.14f, 1.34f, 0f, 6f,
            0f, 0f, 0f, 1f, 0f,
        ),
        previewOverlayArgb = 0x14FF3D81,
        vignetteStrength = 0.12f,
    ),
    NOIR(
        displayName = "Noir",
        swatchStart = Color(0xFF1E293B),
        swatchEnd = Color(0xFFE2E8F0),
        colorMatrix = floatArrayOf(
            0.38f, 0.72f, 0.12f, 0f, -24f,
            0.38f, 0.72f, 0.12f, 0f, -24f,
            0.38f, 0.72f, 0.12f, 0f, -24f,
            0f, 0f, 0f, 1f, 0f,
        ),
        previewOverlayArgb = 0x22000000,
        vignetteStrength = 0.45f,
    ),
    VINTAGE(
        displayName = "Vintage",
        swatchStart = Color(0xFFD97706),
        swatchEnd = Color(0xFF78350F),
        colorMatrix = floatArrayOf(
            0.96f, 0.34f, 0.14f, 0f, 12f,
            0.22f, 0.84f, 0.12f, 0f, 8f,
            0.14f, 0.28f, 0.62f, 0f, 14f,
            0f, 0f, 0f, 1f, 0f,
        ),
        previewOverlayArgb = 0x28C48A47,
        vignetteStrength = 0.38f,
    ),
    CYBER_NEON(
        displayName = "Cyber",
        swatchStart = Color(0xFFD946EF),
        swatchEnd = Color(0xFF06B6D4),
        colorMatrix = floatArrayOf(
            1.28f, 0f, 0.22f, 0f, 10f,
            0f, 0.92f, 0.18f, 0f, -6f,
            0.24f, 0.14f, 1.38f, 0f, 18f,
            0f, 0f, 0f, 1f, 0f,
        ),
        previewOverlayArgb = 0x24A855F7,
        vignetteStrength = 0.34f,
    ),
    SUNSET(
        displayName = "Sunset",
        swatchStart = Color(0xFFFF5E62),
        swatchEnd = Color(0xFFFF9966),
        colorMatrix = floatArrayOf(
            1.30f, 0.10f, 0f, 0f, 18f,
            0.05f, 0.95f, 0f, 0f, 2f,
            0.08f, 0f, 0.88f, 0f, 10f,
            0f, 0f, 0f, 1f, 0f,
        ),
        previewOverlayArgb = 0x28FF5E62,
        vignetteStrength = 0.26f,
    ),
    ARCTIC(
        displayName = "Arctic",
        swatchStart = Color(0xFF38BDF8),
        swatchEnd = Color(0xFF6366F1),
        colorMatrix = floatArrayOf(
            0.86f, 0f, 0.06f, 0f, -6f,
            0f, 1.06f, 0.08f, 0f, 6f,
            0.06f, 0.10f, 1.28f, 0f, 18f,
            0f, 0f, 0f, 1f, 0f,
        ),
        previewOverlayArgb = 0x2438BDF8,
        vignetteStrength = 0.18f,
    ),
    EMERALD(
        displayName = "Forest",
        swatchStart = Color(0xFF10B981),
        swatchEnd = Color(0xFF047857),
        colorMatrix = floatArrayOf(
            0.88f, 0.04f, 0f, 0f, -4f,
            0.05f, 1.22f, 0.04f, 0f, 8f,
            0f, 0.06f, 0.94f, 0f, 2f,
            0f, 0f, 0f, 1f, 0f,
        ),
        previewOverlayArgb = 0x2010B981,
        vignetteStrength = 0.25f,
    ),
    PASTEL(
        displayName = "Pastel",
        swatchStart = Color(0xFFF472B6),
        swatchEnd = Color(0xFFA78BFA),
        colorMatrix = floatArrayOf(
            0.94f, 0.10f, 0.08f, 0f, 24f,
            0.08f, 0.92f, 0.10f, 0f, 20f,
            0.10f, 0.08f, 0.96f, 0f, 26f,
            0f, 0f, 0f, 1f, 0f,
        ),
        previewOverlayArgb = 0x22F472B6,
        vignetteStrength = 0.10f,
    ),
    DRAMATIC(
        displayName = "Cinema",
        swatchStart = Color(0xFF0F766E),
        swatchEnd = Color(0xFFEA580C),
        colorMatrix = floatArrayOf(
            1.28f, -0.08f, -0.06f, 0f, -14f,
            -0.04f, 1.12f, 0.04f, 0f, -10f,
            -0.06f, 0.06f, 1.18f, 0f, -6f,
            0f, 0f, 0f, 1f, 0f,
        ),
        previewOverlayArgb = 0x1E0F766E,
        vignetteStrength = 0.42f,
    ),
    WARM_FILM(
        displayName = "Kodak",
        swatchStart = Color(0xFFF59E0B),
        swatchEnd = Color(0xFFB45309),
        colorMatrix = floatArrayOf(
            1.16f, 0.08f, 0f, 0f, 10f,
            0.02f, 1.04f, 0.02f, 0f, 6f,
            0f, 0.04f, 0.86f, 0f, 8f,
            0f, 0f, 0f, 1f, 0f,
        ),
        previewOverlayArgb = 0x20F59E0B,
        vignetteStrength = 0.30f,
    ),
}

enum class SnapFrameStyle(
    val displayName: String,
    val accentColor: Color,
) {
    NONE("No Frame", Color(0xFF64748B)),
    VHS_98("VHS '98", Color(0xFFFF5A5F)),
    CYBER_HUD("Cyber HUD", Color(0xFF38BDF8)),
    FILM_35MM("35mm Film", Color(0xFFFFB800)),
    SPARKLE_GLOW("Sparkle", Color(0xFFF472B6)),
}

enum class StampTemplate(
    val displayName: String,
    val subtitle: String,
) {
    GEO_CARD("Geo Card", "Map radar + address + date/time"),
    FIELD_PRO("Field Pro", "Survey HUD with compass & altitude"),
    SNAP_GEO("Snap Geo", "Snapchat-style city geofilter"),
    MINIMAL_CORNER("Minimal", "Clean corner watermark"),
    POSTCARD("Postcard", "Polaroid travel border"),
    OFF("Stamp Off", "Filter photo without GPS text"),
}

enum class StampPosition {
    BOTTOM,
    TOP,
}

enum class AspectRatioMode(val label: String, val ratioWidth: Int, val ratioHeight: Int) {
    RATIO_4_3("4:3", 3, 4),
    RATIO_16_9("16:9", 9, 16),
    RATIO_1_1("1:1", 1, 1),
}

enum class FlashModeOption(val label: String) {
    OFF("Off"),
    AUTO("Auto"),
    ON("On"),
}

enum class TimerOption(val label: String, val seconds: Int) {
    OFF("Off", 0),
    THREE("3s", 3),
    TEN("10s", 10),
}

data class StampConfig(
    val template: StampTemplate = StampTemplate.GEO_CARD,
    val position: StampPosition = StampPosition.BOTTOM,
    val frameStyle: SnapFrameStyle = SnapFrameStyle.NONE,
    val showAddress: Boolean = true,
    val showCoordinates: Boolean = true,
    val showDateTime: Boolean = true,
    val showTelemetry: Boolean = true,
    val showMapBadge: Boolean = true,
    val use24HourFormat: Boolean = false,
    val customTag: String = "",
    val showGrid: Boolean = false,
)

data class LiveDateTime(
    val dateFormatted: String = "",
    val dayOfWeek: String = "",
    val timeFormatted: String = "",
    val fullStampLine: String = "",
    val timestampMillis: Long = System.currentTimeMillis(),
)

data class CapturedPhoto(
    val id: Long,
    val uri: Uri,
    val displayName: String,
    val dateTakenMillis: Long,
    val sizeBytes: Long,
)
