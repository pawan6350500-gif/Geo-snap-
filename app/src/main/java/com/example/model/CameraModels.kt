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

/**
 * Real-time tracked face geometry in normalized [0..1] top-left viewfinder/photo coordinates.
 * Shared across the OpenGL ES face-sculpting shader, live AR overlay, and saved photo processor.
 */
data class NormalizedFaceData(
    val hasFace: Boolean = false,
    val faceCenterX: Float = 0.5f,
    val faceCenterY: Float = 0.45f,
    val faceWidth: Float = 0f,
    val faceHeight: Float = 0f,
    val headRollDeg: Float = 0f,
    val leftEyeX: Float = 0.42f,
    val leftEyeY: Float = 0.40f,
    val rightEyeX: Float = 0.58f,
    val rightEyeY: Float = 0.40f,
    val noseTipX: Float = 0.50f,
    val noseTipY: Float = 0.48f,
    val mouthCenterX: Float = 0.50f,
    val mouthCenterY: Float = 0.57f,
    val mouthWidth: Float = 0.14f,
    val mouthHeight: Float = 0.045f,
    val leftCheekX: Float = 0.38f,
    val leftCheekY: Float = 0.50f,
    val rightCheekX: Float = 0.62f,
    val rightCheekY: Float = 0.50f,
    val leftJawX: Float = 0.35f,
    val leftJawY: Float = 0.56f,
    val rightJawX: Float = 0.65f,
    val rightJawY: Float = 0.56f,
    val chinX: Float = 0.50f,
    val chinY: Float = 0.64f,
    val foreheadX: Float = 0.50f,
    val foreheadY: Float = 0.28f,
    val upperLipPoints: List<Pair<Float, Float>> = emptyList(),
    val lowerLipPoints: List<Pair<Float, Float>> = emptyList(),
)

/**
 * Interactive Snapchat / BeautyCam face transformation controls.
 */
data class BeautySettings(
    val enabled: Boolean = true,
    val smoothness: Float = 0.68f, // Airbrush skin smoothing (0..1)
    val fairness: Float = 0.55f,   // Porcelain skin brightening & whitening (0..1)
    val faceSlim: Float = 0.48f,   // V-Line jaw & face-cut sculpting (0..1)
    val eyeEnlarge: Float = 0.35f, // Big sparkling eyes (0..1)
    val lipTint: Float = 0.40f,    // Rosy lip color + cheek blush (0..1)
) {
    val activeSmoothness: Float get() = if (enabled) smoothness.coerceIn(0f, 1f) else 0f
    val activeFairness: Float get() = if (enabled) fairness.coerceIn(0f, 1f) else 0f
    val activeFaceSlim: Float get() = if (enabled) faceSlim.coerceIn(0f, 1f) else 0f
    val activeEyeEnlarge: Float get() = if (enabled) eyeEnlarge.coerceIn(0f, 1f) else 0f
    val activeLipTint: Float get() = if (enabled) lipTint.coerceIn(0f, 1f) else 0f
}

enum class BeautyPreset(
    val label: String,
    val settings: BeautySettings,
) {
    OFF(
        label = "Off",
        settings = BeautySettings(enabled = false, smoothness = 0f, fairness = 0f, faceSlim = 0f, eyeEnlarge = 0f, lipTint = 0f),
    ),
    NATURAL(
        label = "Soft",
        settings = BeautySettings(enabled = true, smoothness = 0.45f, fairness = 0.35f, faceSlim = 0.25f, eyeEnlarge = 0.18f, lipTint = 0.22f),
    ),
    GLOW(
        label = "Porcelain",
        settings = BeautySettings(enabled = true, smoothness = 0.72f, fairness = 0.65f, faceSlim = 0.55f, eyeEnlarge = 0.40f, lipTint = 0.48f),
    ),
    GLAM(
        label = "Snap Max",
        settings = BeautySettings(enabled = true, smoothness = 0.92f, fairness = 0.88f, faceSlim = 0.82f, eyeEnlarge = 0.62f, lipTint = 0.72f),
    ),
}

enum class ArFaceLens {
    NONE,
    DOG_FILTER,
    FIRE_EYES,
    MUSTACHE,
    BOSS_HAT,
    CUTE_HEARTS,
    COOL_SHADES,
    PIXEL_THUG,
    BUTTERFLY_CROWN,
    SPARKLE_BLUSH,
    TINY_HEART_BW,
}

/**
 * Calibrated face-sculpting, porcelain whitening, makeup, oil-paint, and color-grading parameters
 * shared 1:1 between the live OpenGL ES 2.0 GPU shader and the captured high-res photo processor.
 */
data class FilterLookParams(
    val smoothBoost: Float = 0f,     // Extra airbrush skin smoothing (0..0.60)
    val whitenBoost: Float = 0f,     // Face-masked porcelain skin brightening & whitening (0..0.75)
    val slimBoost: Float = 0f,       // V-Line jaw & cheek sculpting boost (0..0.60)
    val eyeBoost: Float = 0f,        // Big sparkling eyes boost (0..0.55)
    val noseSlim: Float = 0f,        // Nose bridge & wing slimming (0..0.50)
    val lipTintBoost: Float = 0f,    // Lip color intensity (0..0.80)
    val lipR: Float = 0.88f,         // Target lip tint R (0..1)
    val lipG: Float = 0.26f,         // Target lip tint G (0..1)
    val lipB: Float = 0.38f,         // Target lip tint B (0..1)
    val blushBoost: Float = 0f,      // Cheek blush intensity (0..0.65)
    val glowStrength: Float = 0f,    // Dreamy highlight bloom / Orton radiance (0..0.65)
    val brightness: Float = 0f,      // Overall soft exposure lift (-0.10..0.20)
    val shadowLift: Float = 0f,      // Under-eye & dark circle lift (0..0.40)
    val contrast: Float = 1.0f,      // Clean portrait contrast (0.90..1.28)
    val warmth: Float = 0f,          // Color temperature (-0.25 cool .. +0.30 golden)
    val tint: Float = 0f,            // Rosy/magenta tint to neutralize green indoor lighting
    val vibrance: Float = 0f,        // Smart skin-protecting vibrance
    val skinRosy: Float = 0f,        // Healthy rosy-fair skin tone shift
    val fade: Float = 0f,            // Creamy lifted blacks
    val grayscale: Float = 0f,       // 0 = full color, 1 = studio Leica B&W
    val oilPaint: Float = 0f,        // 0 = normal, 1 = painterly Kuwahara oil painting canvas
    val vignette: Float = 0f,        // Portrait framing vignette
    val sunFlare: Float = 0f,        // Warm sunlight corner glow
    val arLens: ArFaceLens = ArFaceLens.NONE,
)

/**
 * 19 full face-transforming Snapchat & BeautyCam style lenses (face sculpt + porcelain skin +
 * lip tint + cheek blush + classic AR props like Dog, Fire Eyes, Mustache, Boss Hat, Oil Paint).
 */
enum class CameraFilter(
    val displayName: String,
    val badgeTag: String,
    val swatchStart: Color,
    val swatchEnd: Color,
    val previewOverlayArgb: Long,
    val look: FilterLookParams,
) {
    NORMAL(
        displayName = "Natural",
        badgeTag = "Clean",
        swatchStart = Color(0xFF475569),
        swatchEnd = Color(0xFF94A3B8),
        previewOverlayArgb = 0x00000000L,
        look = FilterLookParams(),
    ),
    PORCELAIN_DOLL(
        displayName = "Porcelain",
        badgeTag = "White Glow",
        swatchStart = Color(0xFFFFF0F5),
        swatchEnd = Color(0xFFFFB6C1),
        previewOverlayArgb = 0x16FFE4EE,
        look = FilterLookParams(
            smoothBoost = 0.45f,
            whitenBoost = 0.62f,
            slimBoost = 0.45f,
            eyeBoost = 0.42f,
            noseSlim = 0.38f,
            lipTintBoost = 0.56f,
            lipR = 0.94f, lipG = 0.30f, lipB = 0.44f,
            blushBoost = 0.42f,
            glowStrength = 0.38f,
            brightness = 0.11f,
            shadowLift = 0.30f,
            contrast = 1.04f,
            warmth = -0.02f,
            tint = 0.10f,
            vibrance = 0.08f,
            skinRosy = 0.30f,
            fade = 0.04f,
            vignette = 0.06f,
        ),
    ),
    DOG_FILTER(
        displayName = "Puppy Dog",
        badgeTag = "AR Dog",
        swatchStart = Color(0xFFD97706),
        swatchEnd = Color(0xFFFDE68A),
        previewOverlayArgb = 0x14FBBF24,
        look = FilterLookParams(
            smoothBoost = 0.44f,
            whitenBoost = 0.50f,
            slimBoost = 0.42f,
            eyeBoost = 0.46f,
            noseSlim = 0.25f,
            lipTintBoost = 0.36f,
            lipR = 0.94f, lipG = 0.36f, lipB = 0.48f,
            blushBoost = 0.40f,
            glowStrength = 0.30f,
            brightness = 0.09f,
            shadowLift = 0.26f,
            contrast = 1.05f,
            warmth = 0.07f,
            tint = 0.08f,
            vibrance = 0.12f,
            skinRosy = 0.28f,
            fade = 0.025f,
            arLens = ArFaceLens.DOG_FILTER,
        ),
    ),
    FIRE_EYES(
        displayName = "Fire Eyes",
        badgeTag = "AR Fire",
        swatchStart = Color(0xFFDC2626),
        swatchEnd = Color(0xFFFACC15),
        previewOverlayArgb = 0x16FF5722,
        look = FilterLookParams(
            smoothBoost = 0.32f,
            whitenBoost = 0.32f,
            slimBoost = 0.42f,
            eyeBoost = 0.32f,
            noseSlim = 0.30f,
            lipTintBoost = 0.34f,
            lipR = 0.86f, lipG = 0.20f, lipB = 0.24f,
            glowStrength = 0.26f,
            brightness = 0.04f,
            shadowLift = 0.16f,
            contrast = 1.15f,
            warmth = 0.16f,
            tint = 0.04f,
            vibrance = 0.22f,
            skinRosy = 0.18f,
            vignette = 0.18f,
            arLens = ArFaceLens.FIRE_EYES,
        ),
    ),
    MUSTACHE(
        displayName = "Mustache",
        badgeTag = "AR Stache",
        swatchStart = Color(0xFF292524),
        swatchEnd = Color(0xFF78716C),
        previewOverlayArgb = 0x10A8A29E,
        look = FilterLookParams(
            smoothBoost = 0.34f,
            whitenBoost = 0.38f,
            slimBoost = 0.40f,
            noseSlim = 0.28f,
            glowStrength = 0.18f,
            brightness = 0.06f,
            shadowLift = 0.20f,
            contrast = 1.10f,
            warmth = 0.08f,
            tint = 0.04f,
            vibrance = 0.14f,
            skinRosy = 0.18f,
            vignette = 0.12f,
            arLens = ArFaceLens.MUSTACHE,
        ),
    ),
    BOSS_HAT(
        displayName = "Boss Hat",
        badgeTag = "AR Hat",
        swatchStart = Color(0xFF1E1B4B),
        swatchEnd = Color(0xFFD97706),
        previewOverlayArgb = 0x12F59E0B,
        look = FilterLookParams(
            smoothBoost = 0.36f,
            whitenBoost = 0.42f,
            slimBoost = 0.46f,
            eyeBoost = 0.24f,
            noseSlim = 0.34f,
            lipTintBoost = 0.38f,
            lipR = 0.86f, lipG = 0.24f, lipB = 0.32f,
            glowStrength = 0.22f,
            brightness = 0.07f,
            shadowLift = 0.22f,
            contrast = 1.12f,
            warmth = 0.09f,
            tint = 0.05f,
            vibrance = 0.16f,
            skinRosy = 0.20f,
            vignette = 0.14f,
            arLens = ArFaceLens.BOSS_HAT,
        ),
    ),
    OIL_PAINT(
        displayName = "Oil Paint",
        badgeTag = "Art Canvas",
        swatchStart = Color(0xFF0EA5E9),
        swatchEnd = Color(0xFFF97316),
        previewOverlayArgb = 0x16F97316,
        look = FilterLookParams(
            smoothBoost = 0.25f,
            whitenBoost = 0.28f,
            slimBoost = 0.32f,
            eyeBoost = 0.24f,
            lipTintBoost = 0.42f,
            lipR = 0.90f, lipG = 0.24f, lipB = 0.34f,
            blushBoost = 0.26f,
            glowStrength = 0.20f,
            brightness = 0.05f,
            shadowLift = 0.18f,
            contrast = 1.16f,
            warmth = 0.10f,
            tint = 0.04f,
            vibrance = 0.32f,
            skinRosy = 0.18f,
            oilPaint = 1.0f,
            vignette = 0.12f,
        ),
    ),
    SNAP_GLAM(
        displayName = "Snap Glam",
        badgeTag = "Face Card",
        swatchStart = Color(0xFFFF6B9D),
        swatchEnd = Color(0xFFFFC3A0),
        previewOverlayArgb = 0x18FF99B8,
        look = FilterLookParams(
            smoothBoost = 0.48f,
            whitenBoost = 0.54f,
            slimBoost = 0.54f,
            eyeBoost = 0.46f,
            noseSlim = 0.44f,
            lipTintBoost = 0.68f,
            lipR = 0.90f, lipG = 0.18f, lipB = 0.32f,
            blushBoost = 0.48f,
            glowStrength = 0.36f,
            brightness = 0.09f,
            shadowLift = 0.28f,
            contrast = 1.08f,
            warmth = 0.04f,
            tint = 0.11f,
            vibrance = 0.14f,
            skinRosy = 0.34f,
            fade = 0.025f,
            vignette = 0.08f,
        ),
    ),
    SNOW_WHITE(
        displayName = "Snow White",
        badgeTag = "Max Fair",
        swatchStart = Color(0xFFFFFFFF),
        swatchEnd = Color(0xFFD6E6FF),
        previewOverlayArgb = 0x18EAF4FF,
        look = FilterLookParams(
            smoothBoost = 0.52f,
            whitenBoost = 0.72f,
            slimBoost = 0.42f,
            eyeBoost = 0.40f,
            noseSlim = 0.35f,
            lipTintBoost = 0.54f,
            lipR = 0.88f, lipG = 0.24f, lipB = 0.42f,
            blushBoost = 0.38f,
            glowStrength = 0.44f,
            brightness = 0.14f,
            shadowLift = 0.34f,
            contrast = 1.05f,
            warmth = -0.07f,
            tint = 0.09f,
            vibrance = 0.06f,
            skinRosy = 0.24f,
            fade = 0.03f,
            vignette = 0.05f,
        ),
    ),
    CUTE_HEARTS(
        displayName = "Cute Hearts",
        badgeTag = "AR Lens",
        swatchStart = Color(0xFFFF4D79),
        swatchEnd = Color(0xFFFFB3C6),
        previewOverlayArgb = 0x18FF80A0,
        look = FilterLookParams(
            smoothBoost = 0.42f,
            whitenBoost = 0.52f,
            slimBoost = 0.44f,
            eyeBoost = 0.44f,
            noseSlim = 0.34f,
            lipTintBoost = 0.62f,
            lipR = 0.96f, lipG = 0.25f, lipB = 0.42f,
            blushBoost = 0.54f,
            glowStrength = 0.34f,
            brightness = 0.09f,
            shadowLift = 0.26f,
            contrast = 1.05f,
            warmth = 0.05f,
            tint = 0.13f,
            vibrance = 0.14f,
            skinRosy = 0.36f,
            fade = 0.03f,
            arLens = ArFaceLens.CUTE_HEARTS,
        ),
    ),
    COOL_SHADES(
        displayName = "Cool Shades",
        badgeTag = "AR Shades",
        swatchStart = Color(0xFF1E293B),
        swatchEnd = Color(0xFF38BDF8),
        previewOverlayArgb = 0x1438BDF8,
        look = FilterLookParams(
            smoothBoost = 0.36f,
            whitenBoost = 0.42f,
            slimBoost = 0.46f,
            eyeBoost = 0.20f,
            noseSlim = 0.36f,
            lipTintBoost = 0.42f,
            lipR = 0.85f, lipG = 0.28f, lipB = 0.36f,
            blushBoost = 0.22f,
            glowStrength = 0.24f,
            brightness = 0.07f,
            shadowLift = 0.22f,
            contrast = 1.11f,
            warmth = 0.03f,
            tint = 0.06f,
            vibrance = 0.18f,
            skinRosy = 0.22f,
            vignette = 0.10f,
            arLens = ArFaceLens.COOL_SHADES,
        ),
    ),
    PIXEL_THUG(
        displayName = "Pixel Vibe",
        badgeTag = "AR 8-Bit",
        swatchStart = Color(0xFF111827),
        swatchEnd = Color(0xFFF59E0B),
        previewOverlayArgb = 0x14F59E0B,
        look = FilterLookParams(
            smoothBoost = 0.34f,
            whitenBoost = 0.38f,
            slimBoost = 0.48f,
            noseSlim = 0.36f,
            lipTintBoost = 0.30f,
            lipR = 0.80f, lipG = 0.26f, lipB = 0.32f,
            glowStrength = 0.18f,
            brightness = 0.06f,
            shadowLift = 0.20f,
            contrast = 1.14f,
            warmth = 0.06f,
            tint = 0.04f,
            vibrance = 0.16f,
            skinRosy = 0.18f,
            vignette = 0.14f,
            arLens = ArFaceLens.PIXEL_THUG,
        ),
    ),
    BUTTERFLY_GLOW(
        displayName = "Butterfly",
        badgeTag = "AR Crown",
        swatchStart = Color(0xFFE0C3FC),
        swatchEnd = Color(0xFF8EC5FC),
        previewOverlayArgb = 0x18E0C3FC,
        look = FilterLookParams(
            smoothBoost = 0.46f,
            whitenBoost = 0.58f,
            slimBoost = 0.46f,
            eyeBoost = 0.45f,
            noseSlim = 0.36f,
            lipTintBoost = 0.58f,
            lipR = 0.92f, lipG = 0.28f, lipB = 0.48f,
            blushBoost = 0.45f,
            glowStrength = 0.42f,
            brightness = 0.10f,
            shadowLift = 0.28f,
            contrast = 1.04f,
            warmth = 0.02f,
            tint = 0.12f,
            vibrance = 0.12f,
            skinRosy = 0.32f,
            fade = 0.035f,
            sunFlare = 0.12f,
            arLens = ArFaceLens.BUTTERFLY_CROWN,
        ),
    ),
    BARBIE_PEACH(
        displayName = "Barbie",
        badgeTag = "Sparkle",
        swatchStart = Color(0xFFFF9A9E),
        swatchEnd = Color(0xFFFECFEF),
        previewOverlayArgb = 0x1AFF9A9E,
        look = FilterLookParams(
            smoothBoost = 0.46f,
            whitenBoost = 0.56f,
            slimBoost = 0.50f,
            eyeBoost = 0.48f,
            noseSlim = 0.40f,
            lipTintBoost = 0.65f,
            lipR = 0.98f, lipG = 0.30f, lipB = 0.50f,
            blushBoost = 0.56f,
            glowStrength = 0.38f,
            brightness = 0.10f,
            shadowLift = 0.26f,
            contrast = 1.05f,
            warmth = 0.06f,
            tint = 0.15f,
            vibrance = 0.16f,
            skinRosy = 0.38f,
            fade = 0.03f,
            arLens = ArFaceLens.SPARKLE_BLUSH,
        ),
    ),
    STUDIO_BW(
        displayName = "B&W Glam",
        badgeTag = "Mono AR",
        swatchStart = Color(0xFF1F2937),
        swatchEnd = Color(0xFFE5E7EB),
        previewOverlayArgb = 0x20000000,
        look = FilterLookParams(
            smoothBoost = 0.48f,
            whitenBoost = 0.55f,
            slimBoost = 0.48f,
            eyeBoost = 0.40f,
            noseSlim = 0.36f,
            lipTintBoost = 0.52f,
            lipR = 0.42f, lipG = 0.14f, lipB = 0.20f,
            glowStrength = 0.26f,
            brightness = 0.08f,
            shadowLift = 0.24f,
            contrast = 1.22f,
            fade = 0.03f,
            grayscale = 1.0f,
            vignette = 0.22f,
            arLens = ArFaceLens.TINY_HEART_BW,
        ),
    ),
    GOLDEN(
        displayName = "Golden",
        badgeTag = "Model",
        swatchStart = Color(0xFFFFC857),
        swatchEnd = Color(0xFFFF7E5F),
        previewOverlayArgb = 0x1EFFB347,
        look = FilterLookParams(
            smoothBoost = 0.38f,
            whitenBoost = 0.42f,
            slimBoost = 0.44f,
            eyeBoost = 0.36f,
            noseSlim = 0.32f,
            lipTintBoost = 0.52f,
            lipR = 0.92f, lipG = 0.32f, lipB = 0.30f,
            blushBoost = 0.34f,
            glowStrength = 0.34f,
            brightness = 0.08f,
            shadowLift = 0.24f,
            contrast = 1.08f,
            warmth = 0.20f,
            tint = 0.08f,
            vibrance = 0.18f,
            skinRosy = 0.26f,
            fade = 0.02f,
            vignette = 0.12f,
            sunFlare = 0.28f,
        ),
    ),
    PARIS(
        displayName = "Paris",
        badgeTag = "Snap #1",
        swatchStart = Color(0xFFFFD6E0),
        swatchEnd = Color(0xFFFFB5C2),
        previewOverlayArgb = 0x16FFD6E0,
        look = FilterLookParams(
            smoothBoost = 0.44f,
            whitenBoost = 0.54f,
            slimBoost = 0.38f,
            eyeBoost = 0.34f,
            noseSlim = 0.30f,
            lipTintBoost = 0.46f,
            lipR = 0.92f, lipG = 0.32f, lipB = 0.45f,
            blushBoost = 0.36f,
            glowStrength = 0.38f,
            brightness = 0.10f,
            shadowLift = 0.28f,
            contrast = 1.05f,
            warmth = 0.05f,
            tint = 0.10f,
            vibrance = 0.10f,
            skinRosy = 0.30f,
            fade = 0.045f,
            vignette = 0.07f,
        ),
    ),
    CHERRY_KISS(
        displayName = "Cherry Kiss",
        badgeTag = "Red Lips",
        swatchStart = Color(0xFFDC2626),
        swatchEnd = Color(0xFFFCA5A5),
        previewOverlayArgb = 0x16F87171,
        look = FilterLookParams(
            smoothBoost = 0.46f,
            whitenBoost = 0.60f,
            slimBoost = 0.46f,
            eyeBoost = 0.38f,
            noseSlim = 0.36f,
            lipTintBoost = 0.78f,
            lipR = 0.92f, lipG = 0.10f, lipB = 0.20f,
            blushBoost = 0.38f,
            glowStrength = 0.32f,
            brightness = 0.10f,
            shadowLift = 0.28f,
            contrast = 1.08f,
            warmth = -0.02f,
            tint = 0.09f,
            vibrance = 0.12f,
            skinRosy = 0.26f,
            fade = 0.02f,
            vignette = 0.08f,
        ),
    ),
    TOKYO(
        displayName = "Tokyo",
        badgeTag = "Airy Fair",
        swatchStart = Color(0xFFA8EDEA),
        swatchEnd = Color(0xFFFED6E3),
        previewOverlayArgb = 0x14A8EDEA,
        look = FilterLookParams(
            smoothBoost = 0.40f,
            whitenBoost = 0.56f,
            slimBoost = 0.40f,
            eyeBoost = 0.38f,
            noseSlim = 0.30f,
            lipTintBoost = 0.44f,
            lipR = 0.92f, lipG = 0.34f, lipB = 0.46f,
            blushBoost = 0.34f,
            glowStrength = 0.30f,
            brightness = 0.11f,
            shadowLift = 0.26f,
            contrast = 1.06f,
            warmth = -0.08f,
            tint = 0.09f,
            vibrance = 0.10f,
            skinRosy = 0.26f,
            fade = 0.03f,
            vignette = 0.06f,
        ),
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
