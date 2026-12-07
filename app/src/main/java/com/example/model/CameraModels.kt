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
 * Shared across the OpenGL ES beauty shader, live AR overlay, and saved photo processor.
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
 * 8-control AI Beauty Studio settings calibrated for natural, texture-preserving Korean Glass Skin
 * and Snapchat-grade portrait retouching.
 */
data class BeautySettings(
    val enabled: Boolean = true,
    val smoothness: Float = 0.52f,       // Edge-preserving texture-retaining skin smoothing (0..1)
    val glow: Float = 0.46f,             // Natural dewy glass-skin radiance & soft light (0..1)
    val brightness: Float = 0.38f,       // Adaptive face-aware exposure & luminous skin lift (0..1)
    val shadowCorrection: Float = 0.48f, // Under-eye dark circle & shadow reduction (0..1)
    val lipTint: Float = 0.34f,          // Natural rosy-pink lip tint (0..1)
    val blush: Float = 0.30f,            // Gentle cheek blush (0..1)
    val eyeEnhance: Float = 0.36f,       // Subtle eye clarity, catchlight & gentle enlargement (0..1)
    val faceReshape: Float = 0.28f,      // Natural V-line jaw & cheek contour (0..1)
) {
    val activeSmoothness: Float get() = if (enabled) smoothness.coerceIn(0f, 1f) else 0f
    val activeGlow: Float get() = if (enabled) glow.coerceIn(0f, 1f) else 0f
    val activeBrightness: Float get() = if (enabled) brightness.coerceIn(0f, 1f) else 0f
    val activeShadowCorrection: Float get() = if (enabled) shadowCorrection.coerceIn(0f, 1f) else 0f
    val activeLipTint: Float get() = if (enabled) lipTint.coerceIn(0f, 1f) else 0f
    val activeBlush: Float get() = if (enabled) blush.coerceIn(0f, 1f) else 0f
    val activeEyeEnhance: Float get() = if (enabled) eyeEnhance.coerceIn(0f, 1f) else 0f
    val activeFaceReshape: Float get() = if (enabled) faceReshape.coerceIn(0f, 1f) else 0f
}

enum class BeautyPreset(
    val label: String,
    val settings: BeautySettings,
) {
    OFF(
        label = "Off",
        settings = BeautySettings(
            enabled = false,
            smoothness = 0f,
            glow = 0f,
            brightness = 0f,
            shadowCorrection = 0f,
            lipTint = 0f,
            blush = 0f,
            eyeEnhance = 0f,
            faceReshape = 0f,
        ),
    ),
    NATURAL(
        label = "Natural",
        settings = BeautySettings(
            enabled = true,
            smoothness = 0.35f,
            glow = 0.25f,
            brightness = 0.24f,
            shadowCorrection = 0.38f,
            lipTint = 0.18f,
            blush = 0.16f,
            eyeEnhance = 0.24f,
            faceReshape = 0.14f,
        ),
    ),
    KOREAN_GLASS(
        label = "Glass Skin",
        settings = BeautySettings(
            enabled = true,
            smoothness = 0.56f,
            glow = 0.62f,
            brightness = 0.48f,
            shadowCorrection = 0.54f,
            lipTint = 0.38f,
            blush = 0.34f,
            eyeEnhance = 0.40f,
            faceReshape = 0.30f,
        ),
    ),
    GLAM(
        label = "Soft Glam",
        settings = BeautySettings(
            enabled = true,
            smoothness = 0.72f,
            glow = 0.58f,
            brightness = 0.56f,
            shadowCorrection = 0.64f,
            lipTint = 0.60f,
            blush = 0.48f,
            eyeEnhance = 0.54f,
            faceReshape = 0.52f,
        ),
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

enum class FilterCategory {
    BEAUTY,
    AR_LENS,
}

/**
 * Calibrated AI Beauty, Korean Glass Skin dewy sheen, makeup, HDR/clarity, and cinematic color
 * grading parameters shared 1:1 between the live OpenGL ES 2.0 GPU shader and the saved high-res
 * photo processor.
 */
data class FilterLookParams(
    val smoothBoost: Float = 0f,     // Texture-preserving bilateral smoothing boost (0..0.55)
    val whitenBoost: Float = 0f,     // Luminous porcelain/fairness lift (0..0.60)
    val dewySheen: Float = 0f,       // Korean Glass Skin cheekbone & nose-bridge dewy hydration glow (0..0.75)
    val slimBoost: Float = 0f,       // Natural V-Line jaw & cheek sculpting boost (0..0.48)
    val eyeBoost: Float = 0f,        // Eye clarity, catchlight & subtle enlargement (0..0.50)
    val noseSlim: Float = 0f,        // Subtle nose refinement (0..0.38)
    val lipTintBoost: Float = 0f,    // Natural lip color tint (0..0.72)
    val lipR: Float = 0.92f,         // Target lip tint R (0..1)
    val lipG: Float = 0.34f,         // Target lip tint G (0..1)
    val lipB: Float = 0.46f,         // Target lip tint B (0..1)
    val blushBoost: Float = 0f,      // Cheek blush intensity (0..0.58)
    val blushR: Float = 0.98f,       // Blush tone R (0..1)
    val blushG: Float = 0.48f,       // Blush tone G (0..1)
    val blushB: Float = 0.58f,       // Blush tone B (0..1)
    val glowStrength: Float = 0f,    // Soft portrait light / Orton highlight glow (0..0.60)
    val brightness: Float = 0f,      // Adaptive face-aware exposure lift (-0.08..0.18)
    val shadowLift: Float = 0f,      // Under-eye dark circle & shadow recovery (0..0.45)
    val clarity: Float = 0f,         // Micro-contrast / HD Portrait & Natural HDR detail (0..0.45)
    val contrast: Float = 1.0f,      // Portrait tonal contrast (0.90..1.26)
    val warmth: Float = 0f,          // Color temperature (-0.25 cool .. +0.32 warm)
    val tint: Float = 0f,            // Rosy/magenta tint balance (-0.12..0.22)
    val vibrance: Float = 0f,        // Smart skin-protecting vibrance (-0.25..0.36)
    val skinRosy: Float = 0f,        // Healthy luminous skin tone warmth/rose (0..0.42)
    val fade: Float = 0f,            // Creamy filmic lifted shadows (0..0.14)
    val sepia: Float = 0f,           // Vintage warm film sepia wash (0..0.55)
    val grayscale: Float = 0f,       // 0 = color, 1 = Leica studio B&W
    val oilPaint: Float = 0f,        // 0 = normal, 1 = painterly Kuwahara oil canvas
    val vignette: Float = 0f,        // Portrait framing vignette (0..0.38)
    val sunFlare: Float = 0f,        // Golden hour / sunset corner sunlight glow (0..0.38)
    val arLens: ArFaceLens = ArFaceLens.NONE,
)

/**
 * Complete GeoSnap filter catalog:
 * - Original (Clean)
 * - 20 Professional AI Beauty & Portrait Presets (led by Korean Glass Skin)
 * - 10 Tracked Snapchat AR Face Lenses (Puppy Dog, Fire Eyes, Mustache, Boss Hat, Cute Hearts,
 *   Cool Shades, Pixel Vibe, Butterfly, Oil Paint, B&W Glam)
 */
enum class CameraFilter(
    val displayName: String,
    val badgeTag: String,
    val category: FilterCategory,
    val swatchStart: Color,
    val swatchEnd: Color,
    val previewOverlayArgb: Long,
    val look: FilterLookParams,
) {
    // --- CLEAN ORIGINAL ---
    NORMAL(
        displayName = "Original",
        badgeTag = "Clean",
        category = FilterCategory.BEAUTY,
        swatchStart = Color(0xFF334155),
        swatchEnd = Color(0xFF64748B),
        previewOverlayArgb = 0x00000000L,
        look = FilterLookParams(),
    ),

    // --- 20 PROFESSIONAL AI BEAUTY & PORTRAIT PRESETS ---
    KOREAN_GLASS(
        displayName = "Korean Glass",
        badgeTag = "Glass Skin",
        category = FilterCategory.BEAUTY,
        swatchStart = Color(0xFFFFF5F8),
        swatchEnd = Color(0xFFFFC2D4),
        previewOverlayArgb = 0x16FFEBF2,
        look = FilterLookParams(
            smoothBoost = 0.36f,
            whitenBoost = 0.42f,
            dewySheen = 0.68f,
            slimBoost = 0.24f,
            eyeBoost = 0.34f,
            noseSlim = 0.20f,
            lipTintBoost = 0.42f,
            lipR = 0.95f, lipG = 0.38f, lipB = 0.50f,
            blushBoost = 0.34f,
            blushR = 1.00f, blushG = 0.54f, blushB = 0.64f,
            glowStrength = 0.40f,
            brightness = 0.08f,
            shadowLift = 0.32f,
            clarity = 0.06f,
            contrast = 1.03f,
            warmth = 0.01f,
            tint = 0.08f,
            vibrance = 0.08f,
            skinRosy = 0.24f,
            fade = 0.025f,
            vignette = 0.04f,
        ),
    ),
    SOFT_GLOW(
        displayName = "Soft Glow",
        badgeTag = "Dewy",
        category = FilterCategory.BEAUTY,
        swatchStart = Color(0xFFFFEDD5),
        swatchEnd = Color(0xFFFED7AA),
        previewOverlayArgb = 0x16FFE8CC,
        look = FilterLookParams(
            smoothBoost = 0.34f,
            whitenBoost = 0.30f,
            dewySheen = 0.48f,
            slimBoost = 0.18f,
            eyeBoost = 0.26f,
            lipTintBoost = 0.30f,
            lipR = 0.92f, lipG = 0.38f, lipB = 0.46f,
            blushBoost = 0.26f,
            glowStrength = 0.46f,
            brightness = 0.07f,
            shadowLift = 0.28f,
            contrast = 1.02f,
            warmth = 0.08f,
            tint = 0.06f,
            vibrance = 0.10f,
            skinRosy = 0.20f,
            fade = 0.035f,
            vignette = 0.06f,
        ),
    ),
    NATURAL_BEAUTY(
        displayName = "Natural Beauty",
        badgeTag = "True Skin",
        category = FilterCategory.BEAUTY,
        swatchStart = Color(0xFFF5E6D3),
        swatchEnd = Color(0xFFD6B99E),
        previewOverlayArgb = 0x10F5E6D3,
        look = FilterLookParams(
            smoothBoost = 0.22f,
            whitenBoost = 0.18f,
            dewySheen = 0.24f,
            slimBoost = 0.12f,
            eyeBoost = 0.22f,
            lipTintBoost = 0.22f,
            lipR = 0.88f, lipG = 0.38f, lipB = 0.44f,
            blushBoost = 0.18f,
            glowStrength = 0.18f,
            brightness = 0.04f,
            shadowLift = 0.26f,
            clarity = 0.12f,
            contrast = 1.04f,
            warmth = 0.03f,
            tint = 0.04f,
            vibrance = 0.08f,
            skinRosy = 0.14f,
        ),
    ),
    DREAMY_PINK(
        displayName = "Dreamy Pink",
        badgeTag = "Pastel",
        category = FilterCategory.BEAUTY,
        swatchStart = Color(0xFFFBCFE8),
        swatchEnd = Color(0xFFF472B6),
        previewOverlayArgb = 0x18F9A8D4,
        look = FilterLookParams(
            smoothBoost = 0.38f,
            whitenBoost = 0.40f,
            dewySheen = 0.44f,
            slimBoost = 0.26f,
            eyeBoost = 0.34f,
            lipTintBoost = 0.48f,
            lipR = 0.96f, lipG = 0.34f, lipB = 0.56f,
            blushBoost = 0.44f,
            blushR = 1.00f, blushG = 0.48f, blushB = 0.68f,
            glowStrength = 0.42f,
            brightness = 0.08f,
            shadowLift = 0.28f,
            contrast = 1.02f,
            warmth = -0.02f,
            tint = 0.16f,
            vibrance = 0.10f,
            skinRosy = 0.32f,
            fade = 0.04f,
            vignette = 0.06f,
        ),
    ),
    FRESH_FACE(
        displayName = "Fresh Face",
        badgeTag = "Airy",
        category = FilterCategory.BEAUTY,
        swatchStart = Color(0xFFCCFBF1),
        swatchEnd = Color(0xFF99F6E4),
        previewOverlayArgb = 0x12CCFBF1,
        look = FilterLookParams(
            smoothBoost = 0.28f,
            whitenBoost = 0.32f,
            dewySheen = 0.40f,
            slimBoost = 0.16f,
            eyeBoost = 0.30f,
            lipTintBoost = 0.28f,
            lipR = 0.94f, lipG = 0.40f, lipB = 0.48f,
            blushBoost = 0.24f,
            glowStrength = 0.26f,
            brightness = 0.08f,
            shadowLift = 0.30f,
            clarity = 0.10f,
            contrast = 1.05f,
            warmth = -0.05f,
            tint = 0.06f,
            vibrance = 0.14f,
            skinRosy = 0.18f,
        ),
    ),
    GOLDEN_HOUR(
        displayName = "Golden Hour",
        badgeTag = "Sunlit",
        category = FilterCategory.BEAUTY,
        swatchStart = Color(0xFFFDE047),
        swatchEnd = Color(0xFFF97316),
        previewOverlayArgb = 0x1AFFB74D,
        look = FilterLookParams(
            smoothBoost = 0.28f,
            whitenBoost = 0.20f,
            dewySheen = 0.36f,
            slimBoost = 0.20f,
            eyeBoost = 0.26f,
            lipTintBoost = 0.34f,
            lipR = 0.92f, lipG = 0.34f, lipB = 0.30f,
            blushBoost = 0.26f,
            blushR = 0.98f, blushG = 0.54f, blushB = 0.40f,
            glowStrength = 0.36f,
            brightness = 0.06f,
            shadowLift = 0.24f,
            contrast = 1.07f,
            warmth = 0.24f,
            tint = 0.06f,
            vibrance = 0.18f,
            skinRosy = 0.20f,
            fade = 0.02f,
            vignette = 0.10f,
            sunFlare = 0.30f,
        ),
    ),
    STUDIO_PORTRAIT(
        displayName = "Studio Portrait",
        badgeTag = "Pro Light",
        category = FilterCategory.BEAUTY,
        swatchStart = Color(0xFFE2E8F0),
        swatchEnd = Color(0xFF475569),
        previewOverlayArgb = 0x10CBD5E1,
        look = FilterLookParams(
            smoothBoost = 0.32f,
            whitenBoost = 0.28f,
            dewySheen = 0.28f,
            slimBoost = 0.22f,
            eyeBoost = 0.36f,
            noseSlim = 0.18f,
            lipTintBoost = 0.32f,
            lipR = 0.88f, lipG = 0.28f, lipB = 0.36f,
            blushBoost = 0.22f,
            glowStrength = 0.22f,
            brightness = 0.06f,
            shadowLift = 0.34f,
            clarity = 0.18f,
            contrast = 1.12f,
            warmth = 0.02f,
            tint = 0.04f,
            vibrance = 0.10f,
            skinRosy = 0.16f,
            vignette = 0.16f,
        ),
    ),
    ROSE_GLOW(
        displayName = "Rose Glow",
        badgeTag = "Rosy",
        category = FilterCategory.BEAUTY,
        swatchStart = Color(0xFFFDA4AF),
        swatchEnd = Color(0xFFE11D48),
        previewOverlayArgb = 0x18FB7185,
        look = FilterLookParams(
            smoothBoost = 0.36f,
            whitenBoost = 0.34f,
            dewySheen = 0.46f,
            slimBoost = 0.24f,
            eyeBoost = 0.30f,
            lipTintBoost = 0.54f,
            lipR = 0.90f, lipG = 0.22f, lipB = 0.38f,
            blushBoost = 0.42f,
            blushR = 0.98f, blushG = 0.42f, blushB = 0.54f,
            glowStrength = 0.38f,
            brightness = 0.06f,
            shadowLift = 0.28f,
            contrast = 1.05f,
            warmth = 0.04f,
            tint = 0.13f,
            vibrance = 0.14f,
            skinRosy = 0.34f,
            fade = 0.025f,
            vignette = 0.08f,
        ),
    ),
    PEACH_MAKEUP(
        displayName = "Peach Makeup",
        badgeTag = "Peach",
        category = FilterCategory.BEAUTY,
        swatchStart = Color(0xFFFDBA74),
        swatchEnd = Color(0xFFFB7185),
        previewOverlayArgb = 0x18FDBA74,
        look = FilterLookParams(
            smoothBoost = 0.38f,
            whitenBoost = 0.36f,
            dewySheen = 0.42f,
            slimBoost = 0.28f,
            eyeBoost = 0.34f,
            noseSlim = 0.22f,
            lipTintBoost = 0.52f,
            lipR = 0.96f, lipG = 0.40f, lipB = 0.34f,
            blushBoost = 0.48f,
            blushR = 1.00f, blushG = 0.56f, blushB = 0.44f,
            glowStrength = 0.34f,
            brightness = 0.07f,
            shadowLift = 0.28f,
            contrast = 1.04f,
            warmth = 0.12f,
            tint = 0.08f,
            vibrance = 0.16f,
            skinRosy = 0.28f,
            fade = 0.025f,
        ),
    ),
    COOL_BEAUTY(
        displayName = "Cool Beauty",
        badgeTag = "Ice Fair",
        category = FilterCategory.BEAUTY,
        swatchStart = Color(0xFFE0F2FE),
        swatchEnd = Color(0xFF38BDF8),
        previewOverlayArgb = 0x14BAE6FD,
        look = FilterLookParams(
            smoothBoost = 0.34f,
            whitenBoost = 0.46f,
            dewySheen = 0.38f,
            slimBoost = 0.24f,
            eyeBoost = 0.34f,
            lipTintBoost = 0.40f,
            lipR = 0.88f, lipG = 0.28f, lipB = 0.48f,
            blushBoost = 0.26f,
            blushR = 0.96f, blushG = 0.50f, blushB = 0.66f,
            glowStrength = 0.30f,
            brightness = 0.09f,
            shadowLift = 0.30f,
            contrast = 1.06f,
            warmth = -0.14f,
            tint = 0.06f,
            vibrance = 0.10f,
            skinRosy = 0.16f,
            vignette = 0.06f,
        ),
    ),
    WARM_PORTRAIT(
        displayName = "Warm Portrait",
        badgeTag = "Cozy",
        category = FilterCategory.BEAUTY,
        swatchStart = Color(0xFFFDE68A),
        swatchEnd = Color(0xFFD97706),
        previewOverlayArgb = 0x16F59E0B,
        look = FilterLookParams(
            smoothBoost = 0.28f,
            whitenBoost = 0.20f,
            dewySheen = 0.26f,
            slimBoost = 0.18f,
            eyeBoost = 0.26f,
            lipTintBoost = 0.34f,
            lipR = 0.88f, lipG = 0.32f, lipB = 0.30f,
            blushBoost = 0.24f,
            blushR = 0.95f, blushG = 0.50f, blushB = 0.40f,
            glowStrength = 0.28f,
            brightness = 0.05f,
            shadowLift = 0.24f,
            clarity = 0.08f,
            contrast = 1.08f,
            warmth = 0.18f,
            tint = 0.04f,
            vibrance = 0.14f,
            skinRosy = 0.18f,
            vignette = 0.12f,
        ),
    ),
    VINTAGE(
        displayName = "Vintage",
        badgeTag = "Film 90s",
        category = FilterCategory.BEAUTY,
        swatchStart = Color(0xFFD6B88D),
        swatchEnd = Color(0xFF785A3D),
        previewOverlayArgb = 0x1CB48C5E,
        look = FilterLookParams(
            smoothBoost = 0.22f,
            whitenBoost = 0.14f,
            slimBoost = 0.16f,
            eyeBoost = 0.20f,
            lipTintBoost = 0.34f,
            lipR = 0.78f, lipG = 0.24f, lipB = 0.26f,
            blushBoost = 0.18f,
            glowStrength = 0.22f,
            brightness = 0.02f,
            shadowLift = 0.18f,
            contrast = 1.08f,
            warmth = 0.16f,
            tint = 0.03f,
            vibrance = -0.10f,
            fade = 0.09f,
            sepia = 0.36f,
            vignette = 0.24f,
        ),
    ),
    CINEMATIC(
        displayName = "Cinematic",
        badgeTag = "Film LUT",
        category = FilterCategory.BEAUTY,
        swatchStart = Color(0xFF0E7490),
        swatchEnd = Color(0xFFEA580C),
        previewOverlayArgb = 0x160E7490,
        look = FilterLookParams(
            smoothBoost = 0.24f,
            whitenBoost = 0.16f,
            slimBoost = 0.20f,
            eyeBoost = 0.28f,
            lipTintBoost = 0.30f,
            lipR = 0.84f, lipG = 0.26f, lipB = 0.30f,
            glowStrength = 0.18f,
            brightness = 0.02f,
            shadowLift = 0.16f,
            clarity = 0.16f,
            contrast = 1.18f,
            warmth = 0.08f,
            tint = -0.04f,
            vibrance = 0.16f,
            fade = 0.05f,
            vignette = 0.24f,
        ),
    ),
    ANGEL_GLOW(
        displayName = "Angel Glow",
        badgeTag = "Ethereal",
        category = FilterCategory.BEAUTY,
        swatchStart = Color(0xFFFFFFFF),
        swatchEnd = Color(0xFFE9D5FF),
        previewOverlayArgb = 0x1AF5F3FF,
        look = FilterLookParams(
            smoothBoost = 0.42f,
            whitenBoost = 0.50f,
            dewySheen = 0.58f,
            slimBoost = 0.26f,
            eyeBoost = 0.36f,
            lipTintBoost = 0.38f,
            lipR = 0.96f, lipG = 0.40f, lipB = 0.54f,
            blushBoost = 0.32f,
            glowStrength = 0.56f,
            brightness = 0.11f,
            shadowLift = 0.36f,
            contrast = 1.00f,
            warmth = -0.04f,
            tint = 0.10f,
            vibrance = 0.06f,
            skinRosy = 0.26f,
            fade = 0.05f,
            sunFlare = 0.16f,
        ),
    ),
    SOFT_GLAM(
        displayName = "Soft Glam",
        badgeTag = "Editorial",
        category = FilterCategory.BEAUTY,
        swatchStart = Color(0xFFF43F5E),
        swatchEnd = Color(0xFFFDA4AF),
        previewOverlayArgb = 0x16FB7185,
        look = FilterLookParams(
            smoothBoost = 0.40f,
            whitenBoost = 0.38f,
            dewySheen = 0.44f,
            slimBoost = 0.36f,
            eyeBoost = 0.40f,
            noseSlim = 0.30f,
            lipTintBoost = 0.62f,
            lipR = 0.90f, lipG = 0.18f, lipB = 0.32f,
            blushBoost = 0.44f,
            glowStrength = 0.32f,
            brightness = 0.07f,
            shadowLift = 0.30f,
            clarity = 0.10f,
            contrast = 1.09f,
            warmth = 0.05f,
            tint = 0.10f,
            vibrance = 0.16f,
            skinRosy = 0.28f,
            fade = 0.02f,
            vignette = 0.10f,
        ),
    ),
    PASTEL_BEAUTY(
        displayName = "Pastel Beauty",
        badgeTag = "Milky",
        category = FilterCategory.BEAUTY,
        swatchStart = Color(0xFFDDD6FE),
        swatchEnd = Color(0xFFFBCFE8),
        previewOverlayArgb = 0x18E9D5FF,
        look = FilterLookParams(
            smoothBoost = 0.38f,
            whitenBoost = 0.44f,
            dewySheen = 0.42f,
            slimBoost = 0.22f,
            eyeBoost = 0.32f,
            lipTintBoost = 0.38f,
            lipR = 0.95f, lipG = 0.42f, lipB = 0.56f,
            blushBoost = 0.36f,
            glowStrength = 0.40f,
            brightness = 0.09f,
            shadowLift = 0.32f,
            contrast = 0.98f,
            warmth = -0.04f,
            tint = 0.12f,
            vibrance = 0.04f,
            skinRosy = 0.24f,
            fade = 0.065f,
        ),
    ),
    CLEAN_GIRL(
        displayName = "Clean Girl",
        badgeTag = "Minimal",
        category = FilterCategory.BEAUTY,
        swatchStart = Color(0xFFFEF3C7),
        swatchEnd = Color(0xFFE5D4C0),
        previewOverlayArgb = 0x12FEF3C7,
        look = FilterLookParams(
            smoothBoost = 0.28f,
            whitenBoost = 0.26f,
            dewySheen = 0.54f,
            slimBoost = 0.18f,
            eyeBoost = 0.28f,
            lipTintBoost = 0.32f,
            lipR = 0.90f, lipG = 0.40f, lipB = 0.44f,
            blushBoost = 0.30f,
            blushR = 0.98f, blushG = 0.54f, blushB = 0.54f,
            glowStrength = 0.28f,
            brightness = 0.06f,
            shadowLift = 0.30f,
            clarity = 0.14f,
            contrast = 1.05f,
            warmth = 0.05f,
            tint = 0.04f,
            vibrance = 0.10f,
            skinRosy = 0.18f,
        ),
    ),
    HD_PORTRAIT(
        displayName = "HD Portrait",
        badgeTag = "Crisp HD",
        category = FilterCategory.BEAUTY,
        swatchStart = Color(0xFF38BDF8),
        swatchEnd = Color(0xFF1D4ED8),
        previewOverlayArgb = 0x1038BDF8,
        look = FilterLookParams(
            smoothBoost = 0.24f,
            whitenBoost = 0.22f,
            dewySheen = 0.22f,
            slimBoost = 0.18f,
            eyeBoost = 0.42f,
            lipTintBoost = 0.28f,
            lipR = 0.88f, lipG = 0.32f, lipB = 0.40f,
            blushBoost = 0.18f,
            glowStrength = 0.14f,
            brightness = 0.05f,
            shadowLift = 0.30f,
            clarity = 0.34f,
            contrast = 1.14f,
            warmth = 0.0f,
            tint = 0.03f,
            vibrance = 0.18f,
            skinRosy = 0.14f,
            vignette = 0.08f,
        ),
    ),
    SUNSET_GLOW(
        displayName = "Sunset Glow",
        badgeTag = "Amber",
        category = FilterCategory.BEAUTY,
        swatchStart = Color(0xFFFF7E5F),
        swatchEnd = Color(0xFFFEB47B),
        previewOverlayArgb = 0x1CFF7E5F,
        look = FilterLookParams(
            smoothBoost = 0.30f,
            whitenBoost = 0.22f,
            dewySheen = 0.38f,
            slimBoost = 0.22f,
            eyeBoost = 0.26f,
            lipTintBoost = 0.42f,
            lipR = 0.94f, lipG = 0.30f, lipB = 0.30f,
            blushBoost = 0.34f,
            blushR = 1.00f, blushG = 0.46f, blushB = 0.42f,
            glowStrength = 0.40f,
            brightness = 0.06f,
            shadowLift = 0.24f,
            contrast = 1.07f,
            warmth = 0.28f,
            tint = 0.11f,
            vibrance = 0.22f,
            skinRosy = 0.26f,
            fade = 0.025f,
            vignette = 0.12f,
            sunFlare = 0.36f,
        ),
    ),
    NATURAL_HDR(
        displayName = "Natural HDR",
        badgeTag = "Vivid HDR",
        category = FilterCategory.BEAUTY,
        swatchStart = Color(0xFF10B981),
        swatchEnd = Color(0xFF0EA5E9),
        previewOverlayArgb = 0x1010B981,
        look = FilterLookParams(
            smoothBoost = 0.20f,
            whitenBoost = 0.18f,
            dewySheen = 0.24f,
            slimBoost = 0.14f,
            eyeBoost = 0.34f,
            lipTintBoost = 0.24f,
            lipR = 0.88f, lipG = 0.32f, lipB = 0.38f,
            blushBoost = 0.16f,
            glowStrength = 0.16f,
            brightness = 0.06f,
            shadowLift = 0.40f,
            clarity = 0.38f,
            contrast = 1.12f,
            warmth = 0.03f,
            tint = 0.02f,
            vibrance = 0.28f,
            skinRosy = 0.14f,
        ),
    ),

    // --- PRESERVED SNAPCHAT AR FACE LENSES ---
    DOG_FILTER(
        displayName = "Puppy Dog",
        badgeTag = "AR Dog",
        category = FilterCategory.AR_LENS,
        swatchStart = Color(0xFFD97706),
        swatchEnd = Color(0xFFFDE68A),
        previewOverlayArgb = 0x14FBBF24,
        look = FilterLookParams(
            smoothBoost = 0.36f,
            whitenBoost = 0.38f,
            dewySheen = 0.36f,
            slimBoost = 0.28f,
            eyeBoost = 0.38f,
            lipTintBoost = 0.32f,
            lipR = 0.94f, lipG = 0.36f, lipB = 0.48f,
            blushBoost = 0.34f,
            glowStrength = 0.28f,
            brightness = 0.07f,
            shadowLift = 0.26f,
            contrast = 1.04f,
            warmth = 0.06f,
            tint = 0.07f,
            vibrance = 0.12f,
            skinRosy = 0.22f,
            arLens = ArFaceLens.DOG_FILTER,
        ),
    ),
    FIRE_EYES(
        displayName = "Fire Eyes",
        badgeTag = "AR Fire",
        category = FilterCategory.AR_LENS,
        swatchStart = Color(0xFFDC2626),
        swatchEnd = Color(0xFFFACC15),
        previewOverlayArgb = 0x16FF5722,
        look = FilterLookParams(
            smoothBoost = 0.28f,
            whitenBoost = 0.24f,
            slimBoost = 0.30f,
            eyeBoost = 0.28f,
            lipTintBoost = 0.30f,
            lipR = 0.86f, lipG = 0.20f, lipB = 0.24f,
            glowStrength = 0.24f,
            brightness = 0.04f,
            shadowLift = 0.18f,
            contrast = 1.14f,
            warmth = 0.14f,
            tint = 0.04f,
            vibrance = 0.20f,
            vignette = 0.16f,
            arLens = ArFaceLens.FIRE_EYES,
        ),
    ),
    MUSTACHE(
        displayName = "Mustache",
        badgeTag = "AR Stache",
        category = FilterCategory.AR_LENS,
        swatchStart = Color(0xFF292524),
        swatchEnd = Color(0xFF78716C),
        previewOverlayArgb = 0x10A8A29E,
        look = FilterLookParams(
            smoothBoost = 0.28f,
            whitenBoost = 0.26f,
            slimBoost = 0.28f,
            glowStrength = 0.16f,
            brightness = 0.05f,
            shadowLift = 0.20f,
            contrast = 1.09f,
            warmth = 0.07f,
            vibrance = 0.14f,
            vignette = 0.12f,
            arLens = ArFaceLens.MUSTACHE,
        ),
    ),
    BOSS_HAT(
        displayName = "Boss Hat",
        badgeTag = "AR Hat",
        category = FilterCategory.AR_LENS,
        swatchStart = Color(0xFF1E1B4B),
        swatchEnd = Color(0xFFD97706),
        previewOverlayArgb = 0x12F59E0B,
        look = FilterLookParams(
            smoothBoost = 0.30f,
            whitenBoost = 0.28f,
            slimBoost = 0.32f,
            eyeBoost = 0.22f,
            lipTintBoost = 0.32f,
            glowStrength = 0.20f,
            brightness = 0.06f,
            shadowLift = 0.22f,
            contrast = 1.11f,
            warmth = 0.08f,
            vibrance = 0.16f,
            vignette = 0.14f,
            arLens = ArFaceLens.BOSS_HAT,
        ),
    ),
    CUTE_HEARTS(
        displayName = "Cute Hearts",
        badgeTag = "AR Hearts",
        category = FilterCategory.AR_LENS,
        swatchStart = Color(0xFFFF4D79),
        swatchEnd = Color(0xFFFFB3C6),
        previewOverlayArgb = 0x18FF80A0,
        look = FilterLookParams(
            smoothBoost = 0.36f,
            whitenBoost = 0.40f,
            dewySheen = 0.44f,
            slimBoost = 0.30f,
            eyeBoost = 0.36f,
            lipTintBoost = 0.52f,
            lipR = 0.96f, lipG = 0.25f, lipB = 0.42f,
            blushBoost = 0.48f,
            glowStrength = 0.32f,
            brightness = 0.08f,
            shadowLift = 0.26f,
            contrast = 1.04f,
            warmth = 0.04f,
            tint = 0.12f,
            vibrance = 0.14f,
            skinRosy = 0.30f,
            fade = 0.025f,
            arLens = ArFaceLens.CUTE_HEARTS,
        ),
    ),
    COOL_SHADES(
        displayName = "Cool Shades",
        badgeTag = "AR Shades",
        category = FilterCategory.AR_LENS,
        swatchStart = Color(0xFF1E293B),
        swatchEnd = Color(0xFF38BDF8),
        previewOverlayArgb = 0x1438BDF8,
        look = FilterLookParams(
            smoothBoost = 0.30f,
            whitenBoost = 0.30f,
            slimBoost = 0.32f,
            lipTintBoost = 0.36f,
            glowStrength = 0.20f,
            brightness = 0.06f,
            shadowLift = 0.22f,
            contrast = 1.10f,
            warmth = 0.03f,
            vibrance = 0.16f,
            vignette = 0.10f,
            arLens = ArFaceLens.COOL_SHADES,
        ),
    ),
    PIXEL_THUG(
        displayName = "Pixel Vibe",
        badgeTag = "AR 8-Bit",
        category = FilterCategory.AR_LENS,
        swatchStart = Color(0xFF111827),
        swatchEnd = Color(0xFFF59E0B),
        previewOverlayArgb = 0x14F59E0B,
        look = FilterLookParams(
            smoothBoost = 0.28f,
            whitenBoost = 0.26f,
            slimBoost = 0.32f,
            glowStrength = 0.16f,
            brightness = 0.05f,
            shadowLift = 0.20f,
            contrast = 1.13f,
            warmth = 0.05f,
            vibrance = 0.16f,
            vignette = 0.14f,
            arLens = ArFaceLens.PIXEL_THUG,
        ),
    ),
    BUTTERFLY_GLOW(
        displayName = "Butterfly",
        badgeTag = "AR Crown",
        category = FilterCategory.AR_LENS,
        swatchStart = Color(0xFFE0C3FC),
        swatchEnd = Color(0xFF8EC5FC),
        previewOverlayArgb = 0x18E0C3FC,
        look = FilterLookParams(
            smoothBoost = 0.38f,
            whitenBoost = 0.44f,
            dewySheen = 0.48f,
            slimBoost = 0.32f,
            eyeBoost = 0.38f,
            lipTintBoost = 0.48f,
            lipR = 0.92f, lipG = 0.28f, lipB = 0.48f,
            blushBoost = 0.38f,
            glowStrength = 0.38f,
            brightness = 0.08f,
            shadowLift = 0.28f,
            contrast = 1.04f,
            warmth = 0.02f,
            tint = 0.12f,
            vibrance = 0.12f,
            skinRosy = 0.26f,
            fade = 0.03f,
            sunFlare = 0.12f,
            arLens = ArFaceLens.BUTTERFLY_CROWN,
        ),
    ),
    OIL_PAINT(
        displayName = "Oil Paint",
        badgeTag = "Art Canvas",
        category = FilterCategory.AR_LENS,
        swatchStart = Color(0xFF0EA5E9),
        swatchEnd = Color(0xFFF97316),
        previewOverlayArgb = 0x16F97316,
        look = FilterLookParams(
            smoothBoost = 0.22f,
            whitenBoost = 0.22f,
            slimBoost = 0.22f,
            eyeBoost = 0.22f,
            lipTintBoost = 0.38f,
            glowStrength = 0.18f,
            brightness = 0.05f,
            shadowLift = 0.18f,
            contrast = 1.15f,
            warmth = 0.10f,
            vibrance = 0.30f,
            oilPaint = 1.0f,
            vignette = 0.12f,
        ),
    ),
    STUDIO_BW(
        displayName = "B&W Glam",
        badgeTag = "Mono AR",
        category = FilterCategory.AR_LENS,
        swatchStart = Color(0xFF1F2937),
        swatchEnd = Color(0xFFE5E7EB),
        previewOverlayArgb = 0x20000000,
        look = FilterLookParams(
            smoothBoost = 0.38f,
            whitenBoost = 0.38f,
            slimBoost = 0.32f,
            eyeBoost = 0.34f,
            lipTintBoost = 0.42f,
            lipR = 0.42f, lipG = 0.14f, lipB = 0.20f,
            glowStrength = 0.22f,
            brightness = 0.07f,
            shadowLift = 0.26f,
            contrast = 1.22f,
            fade = 0.03f,
            grayscale = 1.0f,
            vignette = 0.22f,
            arLens = ArFaceLens.TINY_HEART_BW,
        ),
    ),
    ;

    companion object {
        val beautyPresets: List<CameraFilter> by lazy {
            entries.filter { it.category == FilterCategory.BEAUTY }
        }
        val arLenses: List<CameraFilter> by lazy {
            entries.filter { it.category == FilterCategory.AR_LENS }
        }
    }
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
