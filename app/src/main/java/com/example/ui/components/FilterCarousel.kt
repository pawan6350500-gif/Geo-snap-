package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FaceRetouchingNatural
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.Flare
import androidx.compose.material.icons.filled.HdrOn
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ArFaceLens
import com.example.model.BeautyPreset
import com.example.model.BeautySettings
import com.example.model.CameraFilter
import com.example.model.FilterCategory
import com.example.model.SnapFrameStyle
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.SunburstAmber
import com.example.ui.theme.TelemetryCyan
import kotlin.math.abs
import kotlin.math.roundToInt

private val RoseAccent = Color(0xFFFF7EB3)
private val DewyCyan = Color(0xFF7DD3FC)

@Composable
fun FilterAndFrameCarousel(
    selectedFilter: CameraFilter,
    selectedFrame: SnapFrameStyle,
    beautySettings: BeautySettings = BeautySettings(),
    liveThumbnail: ImageBitmap? = null,
    onFilterSelected: (CameraFilter) -> Unit,
    onFrameSelected: (SnapFrameStyle) -> Unit,
    onBeautyPresetSelected: (BeautyPreset) -> Unit = {},
    onSmoothnessChanged: (Float) -> Unit = {},
    onGlowChanged: (Float) -> Unit = {},
    onBrightnessChanged: (Float) -> Unit = {},
    onShadowCorrectionChanged: (Float) -> Unit = {},
    onLipTintChanged: (Float) -> Unit = {},
    onBlushChanged: (Float) -> Unit = {},
    onEyeEnhanceChanged: (Float) -> Unit = {},
    onFaceReshapeChanged: (Float) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    // 0 = Pro Filters (Original + 20 presets), 1 = AI Beauty (8 sliders), 2 = AR Lenses, 3 = Frames
    var activeTab by rememberSaveable {
        mutableIntStateOf(if (selectedFilter.category == FilterCategory.AR_LENS) 2 else 0)
    }
    val haptics = LocalHapticFeedback.current

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Frosted Dark 4-Mode Segmented Pill: Filters | Beauty | AR Lenses | Frames
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color(0xBF0B0F17))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            CarouselModeChip(
                label = stringResource(R.string.tab_filters),
                icon = Icons.Filled.AutoAwesome,
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                testTag = "tab_filters",
            )
            CarouselModeChip(
                label = stringResource(R.string.tab_beauty),
                icon = Icons.Filled.FaceRetouchingNatural,
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                testTag = "tab_beauty",
            )
            CarouselModeChip(
                label = stringResource(R.string.tab_ar),
                icon = Icons.Filled.Pets,
                selected = activeTab == 2,
                onClick = { activeTab = 2 },
                testTag = "tab_ar",
            )
            CarouselModeChip(
                label = stringResource(R.string.tab_frames),
                icon = Icons.Filled.FilterVintage,
                selected = activeTab == 3,
                onClick = { activeTab = 3 },
                testTag = "tab_frames",
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        when (activeTab) {
            0 -> {
                FilterThumbCarousel(
                    filters = CameraFilter.beautyPresets,
                    selectedFilter = selectedFilter,
                    liveThumbnail = liveThumbnail,
                    onFilterSelected = { filter ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onFilterSelected(filter)
                    },
                    testTag = "filter_carousel",
                )
            }

            1 -> {
                LiveAiBeautyPanel(
                    beauty = beautySettings,
                    onPresetSelected = { preset ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBeautyPresetSelected(preset)
                    },
                    onSmoothnessChanged = onSmoothnessChanged,
                    onGlowChanged = onGlowChanged,
                    onBrightnessChanged = onBrightnessChanged,
                    onShadowCorrectionChanged = onShadowCorrectionChanged,
                    onLipTintChanged = onLipTintChanged,
                    onBlushChanged = onBlushChanged,
                    onEyeEnhanceChanged = onEyeEnhanceChanged,
                    onFaceReshapeChanged = onFaceReshapeChanged,
                )
            }

            2 -> {
                FilterThumbCarousel(
                    filters = CameraFilter.arLenses,
                    selectedFilter = selectedFilter,
                    liveThumbnail = liveThumbnail,
                    onFilterSelected = { filter ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onFilterSelected(filter)
                    },
                    testTag = "ar_lens_carousel",
                )
            }

            else -> {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("frame_carousel"),
                ) {
                    items(SnapFrameStyle.entries, key = { it.name }) { frame ->
                        val isSelected = frame == selectedFrame
                        val icon = when (frame) {
                            SnapFrameStyle.NONE -> Icons.Filled.Block
                            SnapFrameStyle.VHS_98 -> Icons.Filled.Videocam
                            SnapFrameStyle.CYBER_HUD -> Icons.Filled.CenterFocusStrong
                            SnapFrameStyle.FILM_35MM -> Icons.Filled.Movie
                            SnapFrameStyle.SPARKLE_GLOW -> Icons.Filled.FilterVintage
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onFrameSelected(frame)
                                }
                                .padding(vertical = 2.dp)
                                .testTag("frame_${frame.name.lowercase()}"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isSelected) 56.dp else 50.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (isSelected) frame.accentColor.copy(alpha = 0.28f) else ObsidianSurfaceElevated.copy(alpha = 0.88f)
                                    )
                                    .border(
                                        width = if (isSelected) 2.2.dp else 1.dp,
                                        color = if (isSelected) frame.accentColor else GlassBorder,
                                        shape = RoundedCornerShape(16.dp),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = frame.displayName,
                                    tint = if (isSelected) frame.accentColor else Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = frame.displayName,
                                color = if (isSelected) TelemetryCyan else Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterThumbCarousel(
    filters: List<CameraFilter>,
    selectedFilter: CameraFilter,
    liveThumbnail: ImageBitmap?,
    onFilterSelected: (CameraFilter) -> Unit,
    testTag: String,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
    ) {
        items(filters, key = { it.name }) { filter ->
            val isSelected = filter == selectedFilter
            val tileSize by animateDpAsState(
                targetValue = if (isSelected) 60.dp else 52.dp,
                animationSpec = spring(dampingRatio = 0.72f),
                label = "filterThumbSize",
            )
            val borderColor by animateColorAsState(
                targetValue = when {
                    isSelected && filter == CameraFilter.KOREAN_GLASS -> RoseAccent
                    isSelected -> SunburstAmber
                    else -> Color.White.copy(alpha = 0.28f)
                },
                label = "filterThumbBorder",
            )
            val colorFilter = remember(filter) {
                if (filter == CameraFilter.NORMAL) null
                else ColorFilter.colorMatrix(buildFilterPreviewColorMatrix(filter))
            }
            val icon = filterIconFor(filter)
            val badgeLabel = when {
                filter == CameraFilter.KOREAN_GLASS -> "GLASS"
                filter.look.arLens != ArFaceLens.NONE -> "AR"
                filter.look.oilPaint > 0.1f -> "ART"
                filter == CameraFilter.NATURAL_HDR || filter == CameraFilter.HD_PORTRAIT -> "HD"
                else -> null
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(66.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onFilterSelected(filter) }
                    .padding(vertical = 2.dp)
                    .testTag("filter_${filter.name.lowercase()}"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(tileSize)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(filter.swatchStart, filter.swatchEnd),
                                )
                            )
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = borderColor,
                                shape = RoundedCornerShape(18.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (liveThumbnail != null) {
                            Image(
                                bitmap = liveThumbnail,
                                contentDescription = filter.displayName,
                                contentScale = ContentScale.Crop,
                                colorFilter = colorFilter,
                                modifier = Modifier.fillMaxSize(),
                            )
                            // Subtle filter atmosphere & dewy glass gloss over live thumbnail
                            if (filter.previewOverlayArgb != 0L) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color(filter.previewOverlayArgb).copy(alpha = 0.18f)),
                                )
                            }
                            if (filter.look.dewySheen > 0.45f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(
                                                    Color.White.copy(alpha = 0.24f),
                                                    Color.Transparent,
                                                    Color.Transparent,
                                                )
                                            )
                                        ),
                                )
                            }
                            // For AR lenses, overlay crisp corner icon so user sees lens identity on live preview
                            if (filter.category == FilterCategory.AR_LENS) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(4.dp)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xCC0D1118)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = SunburstAmber,
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }
                        } else {
                            // Polished gradient swatch + icon fallback before first live frame arrives
                            val isLightSwatch = filter in setOf(
                                CameraFilter.KOREAN_GLASS,
                                CameraFilter.SOFT_GLOW,
                                CameraFilter.NATURAL_BEAUTY,
                                CameraFilter.FRESH_FACE,
                                CameraFilter.ANGEL_GLOW,
                                CameraFilter.PASTEL_BEAUTY,
                                CameraFilter.CLEAN_GIRL,
                                CameraFilter.COOL_BEAUTY,
                                CameraFilter.DREAMY_PINK,
                                CameraFilter.BUTTERFLY_GLOW,
                            )
                            Icon(
                                imageVector = icon,
                                contentDescription = filter.displayName,
                                tint = if (isLightSwatch) {
                                    Color(0xFF1F1726).copy(alpha = if (isSelected) 0.94f else 0.78f)
                                } else {
                                    Color.White.copy(alpha = if (isSelected) 1f else 0.88f)
                                },
                                modifier = Modifier.size(if (isSelected) 24.dp else 20.dp),
                            )
                        }
                    }

                    if (badgeLabel != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (filter == CameraFilter.KOREAN_GLASS) RoseAccent else SunburstAmber
                                )
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = badgeLabel,
                                color = Color(0xFF140F00),
                                fontSize = 6.8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = filter.displayName,
                    color = when {
                        isSelected && filter == CameraFilter.KOREAN_GLASS -> RoseAccent
                        isSelected -> SunburstAmber
                        else -> Color.White.copy(alpha = 0.88f)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.5.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private data class BeautyToolSpec(
    val id: Int,
    val labelRes: Int,
    val icon: ImageVector,
    val accent: Color,
    val testTag: String,
)

@Composable
private fun LiveAiBeautyPanel(
    beauty: BeautySettings,
    onPresetSelected: (BeautyPreset) -> Unit,
    onSmoothnessChanged: (Float) -> Unit,
    onGlowChanged: (Float) -> Unit,
    onBrightnessChanged: (Float) -> Unit,
    onShadowCorrectionChanged: (Float) -> Unit,
    onLipTintChanged: (Float) -> Unit,
    onBlushChanged: (Float) -> Unit,
    onEyeEnhanceChanged: (Float) -> Unit,
    onFaceReshapeChanged: (Float) -> Unit,
) {
    // 0=Smooth, 1=Glow, 2=Bright, 3=Shadows, 4=Lip Tint, 5=Blush, 6=Eyes, 7=Reshape
    var selectedTool by rememberSaveable { mutableIntStateOf(0) }

    val tools = remember {
        listOf(
            BeautyToolSpec(0, R.string.beauty_smooth, Icons.Filled.AutoAwesome, SunburstAmber, "tool_beauty_smooth"),
            BeautyToolSpec(1, R.string.beauty_glow, Icons.Filled.WaterDrop, DewyCyan, "tool_beauty_glow"),
            BeautyToolSpec(2, R.string.beauty_brightness, Icons.Filled.LightMode, Color(0xFFFFF1B8), "tool_beauty_brightness"),
            BeautyToolSpec(3, R.string.beauty_shadow, Icons.Filled.Contrast, Color(0xFF93C5FD), "tool_beauty_shadow"),
            BeautyToolSpec(4, R.string.beauty_lips, Icons.Filled.ColorLens, Color(0xFFFF5C8A), "tool_beauty_lips"),
            BeautyToolSpec(5, R.string.beauty_blush, Icons.Filled.Favorite, RoseAccent, "tool_beauty_blush"),
            BeautyToolSpec(6, R.string.beauty_eyes, Icons.Filled.RemoveRedEye, Color(0xFFC4B5FD), "tool_beauty_eyes"),
            BeautyToolSpec(7, R.string.beauty_reshape, Icons.Filled.FaceRetouchingNatural, TelemetryCyan, "tool_beauty_reshape"),
        )
    }

    fun valueFor(id: Int): Float = when (id) {
        0 -> beauty.activeSmoothness
        1 -> beauty.activeGlow
        2 -> beauty.activeBrightness
        3 -> beauty.activeShadowCorrection
        4 -> beauty.activeLipTint
        5 -> beauty.activeBlush
        6 -> beauty.activeEyeEnhance
        else -> beauty.activeFaceReshape
    }

    val activeSpec = tools[selectedTool.coerceIn(0, tools.lastIndex)]
    val activeValue = valueFor(activeSpec.id)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xDE0C111A))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp)
            .testTag("beauty_panel"),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        // Row 1: 4 Curated Quick Presets (Off | Natural | Glass Skin | Soft Glam)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            BeautyPreset.entries.forEach { preset ->
                val isSelected = if (!beauty.enabled) {
                    preset == BeautyPreset.OFF
                } else {
                    preset != BeautyPreset.OFF &&
                        abs(beauty.smoothness - preset.settings.smoothness) < 0.05f &&
                        abs(beauty.glow - preset.settings.glow) < 0.05f &&
                        abs(beauty.faceReshape - preset.settings.faceReshape) < 0.05f
                }
                val chipActiveBg = if (preset == BeautyPreset.KOREAN_GLASS) RoseAccent else SunburstAmber

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(if (isSelected) chipActiveBg else Color(0xFF17202E))
                        .border(
                            1.dp,
                            if (isSelected) chipActiveBg else Color.White.copy(alpha = 0.12f),
                            RoundedCornerShape(50),
                        )
                        .clickable { onPresetSelected(preset) }
                        .padding(vertical = 5.dp)
                        .testTag("beauty_preset_${preset.name.lowercase()}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = preset.label,
                        color = if (isSelected) Color(0xFF140F00) else Color.White.copy(alpha = 0.88f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }

        // Row 2: Scrollable 8 AI Beauty Control Chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("beauty_tools_row"),
        ) {
            items(tools, key = { it.id }) { tool ->
                val selected = selectedTool == tool.id
                val toolVal = valueFor(tool.id)
                BeautyToolChip(
                    label = stringResource(tool.labelRes),
                    icon = tool.icon,
                    accent = tool.accent,
                    selected = selected,
                    isActive = toolVal > 0.02f,
                    onClick = { selectedTool = tool.id },
                    testTag = tool.testTag,
                )
            }
        }

        // Row 3: Live Precision Slider for Active Beauty Parameter
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(activeSpec.labelRes),
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier.width(60.dp),
            )
            Slider(
                value = activeValue,
                onValueChange = { v ->
                    when (activeSpec.id) {
                        0 -> onSmoothnessChanged(v)
                        1 -> onGlowChanged(v)
                        2 -> onBrightnessChanged(v)
                        3 -> onShadowCorrectionChanged(v)
                        4 -> onLipTintChanged(v)
                        5 -> onBlushChanged(v)
                        6 -> onEyeEnhanceChanged(v)
                        else -> onFaceReshapeChanged(v)
                    }
                },
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = activeSpec.accent,
                    activeTrackColor = activeSpec.accent,
                    inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("slider_ai_beauty"),
            )
            Text(
                text = "${(activeValue * 100f).roundToInt()}%",
                color = activeSpec.accent,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(36.dp),
            )
        }
    }
}

@Composable
private fun BeautyToolChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    selected: Boolean,
    isActive: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Column(
        modifier = Modifier
            .width(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) Color(0xFF1F2B3E) else Color(0x66161E2B))
            .border(
                width = if (selected) 1.2.dp else 0.8.dp,
                color = if (selected) accent else Color.White.copy(alpha = 0.10f),
                shape = RoundedCornerShape(12.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp, horizontal = 3.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) accent else Color.White.copy(alpha = 0.78f),
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .size(16.dp),
            )
            if (isActive) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.76f),
            fontSize = 9.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CarouselModeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) SunburstAmber else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color(0xFF140F00) else Color.White.copy(alpha = 0.76f),
            modifier = Modifier.size(12.dp),
        )
        Spacer(modifier = Modifier.width(3.5.dp))
        Text(
            text = label,
            color = if (selected) Color(0xFF140F00) else Color.White.copy(alpha = 0.84f),
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

private fun filterIconFor(filter: CameraFilter): ImageVector = when (filter) {
    CameraFilter.NORMAL -> Icons.Filled.CenterFocusStrong
    CameraFilter.KOREAN_GLASS -> Icons.Filled.WaterDrop
    CameraFilter.SOFT_GLOW, CameraFilter.ANGEL_GLOW -> Icons.Filled.Flare
    CameraFilter.NATURAL_BEAUTY, CameraFilter.CLEAN_GIRL -> Icons.Filled.FaceRetouchingNatural
    CameraFilter.DREAMY_PINK, CameraFilter.ROSE_GLOW, CameraFilter.CUTE_HEARTS -> Icons.Filled.Favorite
    CameraFilter.FRESH_FACE, CameraFilter.PASTEL_BEAUTY -> Icons.Filled.AutoAwesome
    CameraFilter.GOLDEN_HOUR, CameraFilter.SUNSET_GLOW, CameraFilter.WARM_PORTRAIT -> Icons.Filled.WbSunny
    CameraFilter.STUDIO_PORTRAIT, CameraFilter.SOFT_GLAM -> Icons.Filled.AutoFixHigh
    CameraFilter.PEACH_MAKEUP -> Icons.Filled.ColorLens
    CameraFilter.COOL_BEAUTY -> Icons.Filled.LightMode
    CameraFilter.VINTAGE -> Icons.Filled.FilterVintage
    CameraFilter.CINEMATIC -> Icons.Filled.Movie
    CameraFilter.HD_PORTRAIT, CameraFilter.NATURAL_HDR -> Icons.Filled.HdrOn
    CameraFilter.DOG_FILTER -> Icons.Filled.Pets
    CameraFilter.FIRE_EYES -> Icons.Filled.Whatshot
    CameraFilter.MUSTACHE -> Icons.Filled.Face
    CameraFilter.BOSS_HAT -> Icons.Filled.WorkspacePremium
    CameraFilter.COOL_SHADES, CameraFilter.PIXEL_THUG -> Icons.Filled.Visibility
    CameraFilter.BUTTERFLY_GLOW -> Icons.Filled.Spa
    CameraFilter.OIL_PAINT -> Icons.Filled.Brush
    CameraFilter.STUDIO_BW -> Icons.Filled.Contrast
}

/**
 * Builds a fast hardware-accelerated Compose [ColorMatrix] previewing each filter's color grading,
 * brightness, contrast, warmth, rosy tint, sepia, and B&W look directly on live camera thumbnails.
 */
internal fun buildFilterPreviewColorMatrix(filter: CameraFilter): ColorMatrix {
    val look = filter.look
    val matrix = ColorMatrix()

    // 1. Saturation / Grayscale
    val sat = if (look.grayscale > 0.5f) {
        0f
    } else {
        (1f + look.vibrance * 0.9f).coerceIn(0.45f, 1.55f)
    }
    matrix.setToSaturation(sat)

    // 2. Contrast + Warmth + Rosy Tint + Brightness lift
    val c = look.contrast.coerceIn(0.85f, 1.32f)
    val lift = (look.brightness * 210f) + (look.whitenBoost * 24f) + (look.fade * 140f)
    val bias = (1f - c) * 127.5f + lift

    val rScale = (1f + look.warmth * 0.32f + look.tint * 0.18f + look.skinRosy * 0.08f).coerceIn(0.75f, 1.35f)
    val gScale = (1f + look.warmth * 0.04f - look.tint * 0.06f).coerceIn(0.80f, 1.20f)
    val bScale = (1f - look.warmth * 0.30f + look.tint * 0.16f).coerceIn(0.72f, 1.35f)

    val grade = ColorMatrix(
        floatArrayOf(
            c * rScale, 0f, 0f, 0f, bias,
            0f, c * gScale, 0f, 0f, bias,
            0f, 0f, c * bScale, 0f, bias,
            0f, 0f, 0f, 1f, 0f,
        )
    )
    matrix.timesAssign(grade)

    // 3. Optional Vintage Sepia wash
    if (look.sepia > 0.01f) {
        val s = look.sepia.coerceIn(0f, 0.7f)
        val inv = 1f - s
        val sepiaMat = ColorMatrix(
            floatArrayOf(
                inv + s * 0.393f, s * 0.769f, s * 0.189f, 0f, 0f,
                s * 0.349f, inv + s * 0.686f, s * 0.168f, 0f, 0f,
                s * 0.272f, s * 0.534f, inv + s * 0.131f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            )
        )
        matrix.timesAssign(sepiaMat)
    }

    return matrix
}
