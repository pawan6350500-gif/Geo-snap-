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
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CameraFilter
import com.example.model.SnapFrameStyle
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassScrim
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.SunburstAmber
import com.example.ui.theme.TelemetryCyan

@Composable
fun FilterAndFrameCarousel(
    selectedFilter: CameraFilter,
    selectedFrame: SnapFrameStyle,
    onFilterSelected: (CameraFilter) -> Unit,
    onFrameSelected: (SnapFrameStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Filters, 1 = Snap Frames
    val haptics = LocalHapticFeedback.current

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Compact segmented mode pill: Filters | Snap Frames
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
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                testTag = "tab_filters",
            )
            CarouselModeChip(
                label = stringResource(R.string.tab_frames),
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                testTag = "tab_frames",
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (activeTab == 0) {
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
                                imageVector = if (filter == CameraFilter.NORMAL) {
                                    Icons.Filled.CenterFocusStrong
                                } else {
                                    Icons.Filled.AutoAwesome
                                },
                                contentDescription = filter.displayName,
                                tint = Color.White.copy(alpha = if (isSelected) 1f else 0.8f),
                                modifier = Modifier.size(if (isSelected) 24.dp else 20.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = filter.displayName,
                            color = if (isSelected) SunburstAmber else Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
            }
        } else {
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

@Composable
private fun CarouselModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) SunburstAmber else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 5.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Filled.ColorLens,
                contentDescription = null,
                tint = Color(0xFF140F00),
                modifier = Modifier.size(13.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
            text = label,
            color = if (selected) Color(0xFF140F00) else Color.White.copy(alpha = 0.82f),
            style = MaterialTheme.typography.labelSmall,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
