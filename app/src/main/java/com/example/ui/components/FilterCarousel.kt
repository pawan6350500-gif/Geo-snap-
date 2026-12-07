package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FaceRetouchingNatural
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.Flare
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ArFaceLens
import com.example.model.BeautyPreset
import com.example.model.BeautySettings
import com.example.model.CameraFilter
import com.example.model.SnapFrameStyle
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassScrim
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.SunburstAmber
import com.example.ui.theme.TelemetryCyan
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun FilterAndFrameCarousel(
    selectedFilter: CameraFilter,
    selectedFrame: SnapFrameStyle,
    beautySettings: BeautySettings = BeautySettings(),
    onFilterSelected: (CameraFilter) -> Unit,
    onFrameSelected: (SnapFrameStyle) -> Unit,
    onBeautyPresetSelected: (BeautyPreset) -> Unit = {},
    onSmoothnessChanged: (Float) -> Unit = {},
    onFairnessChanged: (Float) -> Unit = {},
    onFaceSlimChanged: (Float) -> Unit = {},
    onEyeEnlargeChanged: (Float) -> Unit = {},
    onLipTintChanged: (Float) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    // 0 = Snap Lenses, 1 = Face Sculpt, 2 = Frames
    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    val haptics = LocalHapticFeedback.current

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Segmented mode pill: Snap Lenses | Face Sculpt | Frames
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(GlassScrim)
                .border(1.dp, GlassBorder, RoundedCornerShape(50))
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
                label = stringResource(R.string.tab_frames),
                icon = Icons.Filled.FilterVintage,
                selected = activeTab == 2,
                onClick = { activeTab = 2 },
                testTag = "tab_frames",
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        when (activeTab) {
            0 -> {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("filter_carousel"),
                ) {
                    items(CameraFilter.entries, key = { it.name }) { filter ->
                        val isSelected = filter == selectedFilter
                        val circleSize by animateDpAsState(
                            targetValue = if (isSelected) 56.dp else 48.dp,
                            animationSpec = spring(dampingRatio = 0.72f),
                            label = "filterSize",
                        )
                        val borderColor by animateColorAsState(
                            targetValue = if (isSelected) SunburstAmber else Color.White.copy(alpha = 0.35f),
                            label = "filterBorder",
                        )
                        val icon = when (filter) {
                            CameraFilter.NORMAL -> Icons.Filled.CenterFocusStrong
                            CameraFilter.DOG_FILTER -> Icons.Filled.Pets
                            CameraFilter.FIRE_EYES -> Icons.Filled.Whatshot
                            CameraFilter.MUSTACHE -> Icons.Filled.Face
                            CameraFilter.BOSS_HAT -> Icons.Filled.WorkspacePremium
                            CameraFilter.OIL_PAINT -> Icons.Filled.Brush
                            CameraFilter.CUTE_HEARTS, CameraFilter.CHERRY_KISS -> Icons.Filled.Favorite
                            CameraFilter.COOL_SHADES, CameraFilter.PIXEL_THUG -> Icons.Filled.Visibility
                            CameraFilter.BUTTERFLY_GLOW -> Icons.Filled.Spa
                            CameraFilter.GOLDEN -> Icons.Filled.WbSunny
                            CameraFilter.PORCELAIN_DOLL, CameraFilter.SNOW_WHITE, CameraFilter.BARBIE_PEACH -> Icons.Filled.Flare
                            else -> Icons.Filled.FaceRetouchingNatural
                        }
                        val isLightSwatch = filter in setOf(
                            CameraFilter.PORCELAIN_DOLL,
                            CameraFilter.SNOW_WHITE,
                            CameraFilter.PARIS,
                            CameraFilter.TOKYO,
                            CameraFilter.BUTTERFLY_GLOW,
                        )
                        val hasAr = filter.look.arLens != ArFaceLens.NONE
                        val badgeLabel = when {
                            hasAr -> "AR"
                            filter.look.oilPaint > 0.1f -> "ART"
                            else -> null
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onFilterSelected(filter)
                                }
                                .padding(vertical = 2.dp)
                                .testTag("filter_${filter.name.lowercase()}"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Box(
                                    modifier = Modifier
                                        .size(circleSize)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(filter.swatchStart, filter.swatchEnd),
                                            )
                                        )
                                        .border(
                                            width = if (isSelected) 2.8.dp else 1.2.dp,
                                            color = borderColor,
                                            shape = CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = filter.displayName,
                                        tint = if (isLightSwatch) {
                                            Color(0xFF1F1726).copy(alpha = if (isSelected) 0.92f else 0.78f)
                                        } else {
                                            Color.White.copy(alpha = if (isSelected) 1f else 0.88f)
                                        },
                                        modifier = Modifier.size(if (isSelected) 24.dp else 20.dp),
                                    )
                                }
                                if (badgeLabel != null) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .clip(RoundedCornerShape(50))
                                            .background(SunburstAmber)
                                            .padding(horizontal = 4.dp, vertical = 1.dp),
                                    ) {
                                        Text(
                                            text = badgeLabel,
                                            color = Color(0xFF140F00),
                                            fontSize = 7.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = filter.displayName,
                                color = if (isSelected) SunburstAmber else Color.White.copy(alpha = 0.88f),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            1 -> {
                LiveFaceSculptPanel(
                    beauty = beautySettings,
                    onPresetSelected = { preset ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBeautyPresetSelected(preset)
                    },
                    onSmoothnessChanged = onSmoothnessChanged,
                    onFairnessChanged = onFairnessChanged,
                    onFaceSlimChanged = onFaceSlimChanged,
                    onEyeEnlargeChanged = onEyeEnlargeChanged,
                    onLipTintChanged = onLipTintChanged,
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
                                    .size(if (isSelected) 54.dp else 48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (isSelected) frame.accentColor.copy(alpha = 0.25f) else ObsidianSurfaceElevated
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
private fun LiveFaceSculptPanel(
    beauty: BeautySettings,
    onPresetSelected: (BeautyPreset) -> Unit,
    onSmoothnessChanged: (Float) -> Unit,
    onFairnessChanged: (Float) -> Unit,
    onFaceSlimChanged: (Float) -> Unit,
    onEyeEnlargeChanged: (Float) -> Unit,
    onLipTintChanged: (Float) -> Unit,
) {
    // 0=Smooth, 1=Fair/White, 2=Face Cut Slim, 3=Big Eyes, 4=Lips/Blush
    var selectedControl by rememberSaveable { mutableIntStateOf(1) }

    val activeValue = when (selectedControl) {
        0 -> beauty.activeSmoothness
        1 -> beauty.activeFairness
        2 -> beauty.activeFaceSlim
        3 -> beauty.activeEyeEnlarge
        else -> beauty.activeLipTint
    }
    val activeAccent = when (selectedControl) {
        0 -> SunburstAmber
        1 -> Color(0xFFFFE4EC)
        2 -> TelemetryCyan
        3 -> Color(0xFFA78BFA)
        else -> Color(0xFFFF5C8A)
    }
    val activeLabel = when (selectedControl) {
        0 -> stringResource(R.string.beauty_smooth)
        1 -> stringResource(R.string.beauty_fair)
        2 -> stringResource(R.string.beauty_slim)
        3 -> stringResource(R.string.beauty_eyes)
        else -> stringResource(R.string.beauty_lips)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(ObsidianSurfaceElevated.copy(alpha = 0.94f))
            .border(1.dp, GlassBorder, RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("beauty_panel"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Row 1: Quick Presets (Off | Soft | Porcelain | Snap Max)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            BeautyPreset.entries.forEach { preset ->
                val isSelected = if (!beauty.enabled) {
                    preset == BeautyPreset.OFF
                } else {
                    preset != BeautyPreset.OFF &&
                        abs(beauty.smoothness - preset.settings.smoothness) < 0.06f &&
                        abs(beauty.fairness - preset.settings.fairness) < 0.06f &&
                        abs(beauty.faceSlim - preset.settings.faceSlim) < 0.06f
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(if (isSelected) SunburstAmber else Color(0xFF1A2230))
                        .border(
                            1.dp,
                            if (isSelected) SunburstAmber else GlassBorder,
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

        // Row 2: 5 Face-Sculpt Tool Chips (Smooth | Fair | Face Cut | Big Eyes | Lips)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SculptToolChip(
                label = stringResource(R.string.beauty_smooth),
                icon = Icons.Filled.AutoAwesome,
                selected = selectedControl == 0,
                onClick = { selectedControl = 0 },
                modifier = Modifier.weight(1f),
                testTag = "tool_beauty_smooth",
            )
            SculptToolChip(
                label = stringResource(R.string.beauty_fair),
                icon = Icons.Filled.Flare,
                selected = selectedControl == 1,
                onClick = { selectedControl = 1 },
                modifier = Modifier.weight(1f),
                testTag = "tool_beauty_fair",
            )
            SculptToolChip(
                label = stringResource(R.string.beauty_slim),
                icon = Icons.Filled.FaceRetouchingNatural,
                selected = selectedControl == 2,
                onClick = { selectedControl = 2 },
                modifier = Modifier.weight(1f),
                testTag = "tool_beauty_slim",
            )
            SculptToolChip(
                label = stringResource(R.string.beauty_eyes),
                icon = Icons.Filled.RemoveRedEye,
                selected = selectedControl == 3,
                onClick = { selectedControl = 3 },
                modifier = Modifier.weight(1f),
                testTag = "tool_beauty_eyes",
            )
            SculptToolChip(
                label = stringResource(R.string.beauty_lips),
                icon = Icons.Filled.ColorLens,
                selected = selectedControl == 4,
                onClick = { selectedControl = 4 },
                modifier = Modifier.weight(1f),
                testTag = "tool_beauty_lips",
            )
        }

        // Row 3: Single Big Smooth Live Slider for Active Tool
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = activeLabel,
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(56.dp),
            )
            Slider(
                value = activeValue,
                onValueChange = { v ->
                    when (selectedControl) {
                        0 -> onSmoothnessChanged(v)
                        1 -> onFairnessChanged(v)
                        2 -> onFaceSlimChanged(v)
                        3 -> onEyeEnlargeChanged(v)
                        else -> onLipTintChanged(v)
                    }
                },
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = activeAccent,
                    activeTrackColor = activeAccent,
                    inactiveTrackColor = Color.White.copy(alpha = 0.2f),
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("slider_face_sculpt"),
            )
            Text(
                text = "${(activeValue * 100f).roundToInt()}%",
                color = activeAccent,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(36.dp),
            )
        }
    }
}

@Composable
private fun SculptToolChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Color(0xFF283448) else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) TelemetryCyan else Color.Transparent,
                shape = RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) TelemetryCyan else Color.White.copy(alpha = 0.72f),
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = label,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.72f),
            fontSize = 9.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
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
            .padding(horizontal = 11.dp, vertical = 5.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color(0xFF140F00) else Color.White.copy(alpha = 0.72f),
            modifier = Modifier.size(13.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = if (selected) Color(0xFF140F00) else Color.White.copy(alpha = 0.82f),
            style = MaterialTheme.typography.labelSmall,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
