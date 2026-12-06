package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.LiveDateTime
import com.example.model.LocationData
import com.example.model.SnapFrameStyle
import com.example.model.StampConfig
import com.example.model.StampPosition
import com.example.model.StampTemplate
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassScrim
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SnapCoral
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.SunburstAmber
import com.example.ui.theme.SunburstAmberLight
import com.example.ui.theme.TelemetryCyan
import java.util.Locale

@Composable
fun LiveSnapFrameOverlay(
    frameStyle: SnapFrameStyle,
    modifier: Modifier = Modifier,
) {
    if (frameStyle == SnapFrameStyle.NONE) return

    Box(modifier = modifier.fillMaxSize()) {
        when (frameStyle) {
            SnapFrameStyle.VHS_98 -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pad = size.minDimension * 0.045f
                    val len = size.minDimension * 0.075f
                    val stroke = 2.dp.toPx()
                    drawBrackets(pad, len, Color.White.copy(alpha = 0.72f), stroke)
                    var y = 0f
                    val step = 6.dp.toPx()
                    while (y < size.height) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.06f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f,
                        )
                        y += step
                    }
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 24.dp, top = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(SnapCoral),
                    )
                    Text(
                        text = "REC  SP  VHS '98",
                        color = Color.White,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        style = MaterialTheme.typography.labelSmall.copy(
                            shadow = Shadow(Color.Black, Offset(0f, 2f), 4f),
                        ),
                    )
                }
            }

            SnapFrameStyle.CYBER_HUD -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pad = size.minDimension * 0.038f
                    val len = size.minDimension * 0.085f
                    drawBrackets(pad, len, TelemetryCyan, 2.2.dp.toPx())
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension * 0.04f
                    drawCircle(
                        color = TelemetryCyan.copy(alpha = 0.42f),
                        radius = r,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                    drawLine(TelemetryCyan.copy(alpha = 0.45f), Offset(cx - r * 1.6f, cy), Offset(cx - r * 0.6f, cy), 1.5.dp.toPx())
                    drawLine(TelemetryCyan.copy(alpha = 0.45f), Offset(cx + r * 0.6f, cy), Offset(cx + r * 1.6f, cy), 1.5.dp.toPx())
                    drawLine(TelemetryCyan.copy(alpha = 0.45f), Offset(cx, cy - r * 1.6f), Offset(cx, cy - r * 0.6f), 1.5.dp.toPx())
                    drawLine(TelemetryCyan.copy(alpha = 0.45f), Offset(cx, cy + r * 0.6f), Offset(cx, cy + r * 1.6f), 1.5.dp.toPx())
                }
                Text(
                    text = "GEOSNAP // OPTICAL LINK",
                    color = TelemetryCyan,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 24.dp, top = 22.dp),
                )
            }

            SnapFrameStyle.FILM_35MM -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stripW = size.minDimension * 0.046f
                    drawRect(Color(0xE60C0E12), Offset.Zero, Size(stripW, size.height))
                    drawRect(Color(0xE60C0E12), Offset(size.width - stripW, 0f), Size(stripW, size.height))
                    val holeW = stripW * 0.46f
                    val holeH = stripW * 0.72f
                    val gap = holeH * 1.65f
                    var y = gap * 0.5f
                    while (y + holeH < size.height) {
                        drawRoundRect(
                            color = Color(0xDCEBF0F8),
                            topLeft = Offset((stripW - holeW) / 2f, y),
                            size = Size(holeW, holeH),
                            cornerRadius = CornerRadius(holeW * 0.25f),
                        )
                        drawRoundRect(
                            color = Color(0xDCEBF0F8),
                            topLeft = Offset(size.width - stripW + (stripW - holeW) / 2f, y),
                            size = Size(holeW, holeH),
                            cornerRadius = CornerRadius(holeW * 0.25f),
                        )
                        y += gap
                    }
                }
            }

            SnapFrameStyle.SPARKLE_GLOW -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                SunburstAmber.copy(alpha = 0.22f),
                                Color.Transparent,
                                Color(0xFFF472B6).copy(alpha = 0.24f),
                            ),
                        ),
                    )
                    val stars = listOf(
                        Triple(0.11f, 0.14f, 0.026f),
                        Triple(0.87f, 0.17f, 0.032f),
                        Triple(0.16f, 0.28f, 0.016f),
                        Triple(0.83f, 0.30f, 0.018f),
                        Triple(0.90f, 0.62f, 0.024f),
                        Triple(0.09f, 0.68f, 0.020f),
                    )
                    val unit = size.minDimension
                    for ((rx, ry, rFactor) in stars) {
                        val cx = size.width * rx
                        val cy = size.height * ry
                        val rad = unit * rFactor
                        val inner = rad * 0.22f
                        val path = Path().apply {
                            moveTo(cx, cy - rad)
                            lineTo(cx + inner, cy - inner)
                            lineTo(cx + rad, cy)
                            lineTo(cx + inner, cy + inner)
                            lineTo(cx, cy + rad)
                            lineTo(cx - inner, cy + inner)
                            lineTo(cx - rad, cy)
                            lineTo(cx - inner, cy - inner)
                            close()
                        }
                        drawPath(path, Color(0xEEFFF5D2))
                    }
                }
            }

            SnapFrameStyle.NONE -> Unit
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBrackets(
    pad: Float,
    len: Float,
    color: Color,
    strokeWidth: Float,
) {
    val left = pad
    val top = pad
    val right = size.width - pad
    val bottom = size.height - pad
    drawLine(color, Offset(left, top), Offset(left + len, top), strokeWidth)
    drawLine(color, Offset(left, top), Offset(left, top + len), strokeWidth)
    drawLine(color, Offset(right - len, top), Offset(right, top), strokeWidth)
    drawLine(color, Offset(right, top), Offset(right, top + len), strokeWidth)
    drawLine(color, Offset(left, bottom - len), Offset(left, bottom), strokeWidth)
    drawLine(color, Offset(left, bottom), Offset(left + len, bottom), strokeWidth)
    drawLine(color, Offset(right, bottom - len), Offset(right, bottom), strokeWidth)
    drawLine(color, Offset(right - len, bottom), Offset(right, bottom), strokeWidth)
}

@Composable
fun LiveStampOverlay(
    config: StampConfig,
    location: LocationData,
    dateTime: LiveDateTime,
    modifier: Modifier = Modifier,
) {
    if (config.template == StampTemplate.OFF) return

    Box(modifier = modifier.fillMaxSize()) {
        val alignment = if (config.position == StampPosition.TOP && config.template != StampTemplate.POSTCARD) {
            Alignment.TopCenter
        } else {
            Alignment.BottomCenter
        }

        when (config.template) {
            StampTemplate.GEO_CARD -> GeoCardOverlay(
                config = config,
                location = location,
                dateTime = dateTime,
                modifier = Modifier
                    .align(alignment)
                    .padding(14.dp),
            )

            StampTemplate.FIELD_PRO -> FieldProOverlay(
                config = config,
                location = location,
                dateTime = dateTime,
                modifier = Modifier.align(alignment),
            )

            StampTemplate.SNAP_GEO -> SnapGeoOverlay(
                config = config,
                location = location,
                dateTime = dateTime,
                modifier = Modifier
                    .align(alignment)
                    .padding(horizontal = 16.dp, vertical = 18.dp),
            )

            StampTemplate.MINIMAL_CORNER -> MinimalCornerOverlay(
                config = config,
                location = location,
                dateTime = dateTime,
                modifier = Modifier.align(alignment),
            )

            StampTemplate.POSTCARD -> PostcardOverlay(
                config = config,
                location = location,
                dateTime = dateTime,
                modifier = Modifier.fillMaxSize(),
            )

            StampTemplate.OFF -> Unit
        }
    }
}

@Composable
private fun GeoCardOverlay(
    config: StampConfig,
    location: LocationData,
    dateTime: LiveDateTime,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(GlassScrim)
            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left vertical gradient accent indicator
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(64.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Brush.verticalGradient(listOf(SunburstAmber, TelemetryCyan))),
        )
        Spacer(modifier = Modifier.width(8.dp))

        if (config.showMapBadge) {
            MiniRadarMapTile(modifier = Modifier.size(66.dp))
            Spacer(modifier = Modifier.width(10.dp))
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (config.showAddress) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = SunburstAmber,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = location.primaryPlaceTitle,
                        color = Color.White,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = location.detailedAddressLine,
                    color = Color(0xFFDCE4EE),
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (config.showCoordinates) {
                Text(
                    text = "LAT ${location.formatLat()} • LON ${location.formatLon()}",
                    color = TelemetryCyan,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (config.showTelemetry) {
                Text(
                    text = "ALT ${location.formatAltitude()} • HDG ${location.formatCompass()} • ${location.formatAccuracy()}",
                    color = TelemetryCyan.copy(alpha = 0.85f),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (config.showDateTime) {
                Text(
                    text = "${dateTime.dayOfWeek}, ${dateTime.dateFormatted} • ${dateTime.timeFormatted}",
                    color = SunburstAmber,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (config.customTag.isNotBlank()) {
                Text(
                    text = "# ${config.customTag.trim()}",
                    color = SunburstAmberLight,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MiniRadarMapTile(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF0D1E2E), Color(0xFF132C42)),
                )
            )
            .border(1.dp, TelemetryCyan.copy(alpha = 0.45f), RoundedCornerShape(11.dp)),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = size.width / 4f
            for (i in 1..3) {
                drawLine(TelemetryCyan.copy(alpha = 0.22f), Offset(step * i, 0f), Offset(step * i, size.height), 1f)
                drawLine(TelemetryCyan.copy(alpha = 0.22f), Offset(0f, step * i), Offset(size.width, step * i), 1f)
            }
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(TelemetryCyan.copy(alpha = 0.35f), size.width * 0.23f, center, style = Stroke(1.2.dp.toPx()))
            drawCircle(TelemetryCyan.copy(alpha = 0.22f), size.width * 0.39f, center, style = Stroke(1.dp.toPx()))
            drawCircle(SunburstAmber.copy(alpha = 0.35f), size.width * 0.16f, center)
            drawCircle(SunburstAmber, size.width * 0.085f, center)
            drawCircle(Color(0xFF0B0E11), size.width * 0.032f, center)
        }
    }
}

@Composable
private fun FieldProOverlay(
    config: StampConfig,
    location: LocationData,
    dateTime: LiveDateTime,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xD8080C12)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(SunburstAmber),
        )
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = if (config.showDateTime) {
                    "GEOSNAP FIELD LOG  |  ${dateTime.dateFormatted}  ${dateTime.timeFormatted}"
                } else {
                    "GEOSNAP FIELD TELEMETRY"
                },
                color = SunburstAmber,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (config.showCoordinates) {
                Text(
                    text = "LAT ${location.formatLat()}   LON ${location.formatLon()}",
                    color = Color.White,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (config.showTelemetry) {
                Text(
                    text = "ALT ${location.formatAltitude()}   HDG ${location.formatCompass()}   ACC ${location.formatAccuracy()}",
                    color = TelemetryCyan,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (config.showAddress) {
                Text(
                    text = location.detailedAddressLine,
                    color = Color(0xFFCBD5E1),
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (config.customTag.isNotBlank()) {
                Text(
                    text = "NOTE: ${config.customTag.trim()}",
                    color = SunburstAmberLight,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SnapGeoOverlay(
    config: StampConfig,
    location: LocationData,
    dateTime: LiveDateTime,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        val subLine = buildList {
            if (config.showCoordinates) add("${location.formatLat()} ${location.formatLon()}")
            if (config.customTag.isNotBlank()) add(config.customTag.trim())
        }.joinToString(" • ")

        if (subLine.isNotBlank()) {
            Text(
                text = subLine,
                color = SunburstAmber,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                style = MaterialTheme.typography.labelSmall.copy(
                    shadow = Shadow(Color.Black, Offset(0f, 2f), 6f),
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (config.showAddress) {
            Text(
                text = (location.city.ifBlank { location.primaryPlaceTitle }).uppercase(Locale.getDefault()),
                color = Color.White,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 28.sp,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.headlineMedium.copy(
                    shadow = Shadow(Color.Black.copy(alpha = 0.85f), Offset(0f, 4f), 10f),
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (config.showDateTime) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xCC0F172A))
                    .border(1.2.dp, SunburstAmber, RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 5.dp),
            ) {
                Text(
                    text = "${dateTime.dayOfWeek.uppercase(Locale.US)} • ${dateTime.dateFormatted} • ${dateTime.timeFormatted}",
                    color = Color.White,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MinimalCornerOverlay(
    config: StampConfig,
    location: LocationData,
    dateTime: LiveDateTime,
    modifier: Modifier = Modifier,
) {
    val isTop = config.position == StampPosition.TOP
    val scrimColors = if (isTop) {
        listOf(Color.Black.copy(alpha = 0.62f), Color.Transparent)
    } else {
        listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(scrimColors))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (config.showDateTime) {
            Text(
                text = "${dateTime.dateFormatted} • ${dateTime.timeFormatted}",
                color = SunburstAmberLight,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                style = MaterialTheme.typography.labelSmall.copy(
                    shadow = Shadow(Color.Black, Offset(0f, 2f), 5f),
                ),
            )
        }
        if (config.showAddress) {
            Text(
                text = location.primaryPlaceTitle,
                color = Color.White,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                style = MaterialTheme.typography.titleMedium.copy(
                    shadow = Shadow(Color.Black, Offset(0f, 2f), 6f),
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = location.detailedAddressLine,
                color = Color(0xFFF1F5F9),
                fontSize = 11.5.sp,
                style = MaterialTheme.typography.bodySmall.copy(
                    shadow = Shadow(Color.Black, Offset(0f, 2f), 5f),
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (config.showCoordinates) {
            Text(
                text = "${location.formatLat()}, ${location.formatLon()}",
                color = Color.White.copy(alpha = 0.9f),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.5.sp,
                style = MaterialTheme.typography.labelSmall.copy(
                    shadow = Shadow(Color.Black, Offset(0f, 2f), 5f),
                ),
            )
        }
        if (config.customTag.isNotBlank()) {
            Text(
                text = config.customTag.trim(),
                color = SunburstAmber,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PostcardOverlay(
    config: StampConfig,
    location: LocationData,
    dateTime: LiveDateTime,
    modifier: Modifier = Modifier,
) {
    val cream = Color(0xFFFAF6EE)
    Box(modifier = modifier.fillMaxSize()) {
        // Top, left, right polaroid border strips
        Box(modifier = Modifier.fillMaxWidth().height(10.dp).background(cream).align(Alignment.TopCenter))
        Box(modifier = Modifier.fillMaxHeight().width(10.dp).background(cream).align(Alignment.CenterStart))
        Box(modifier = Modifier.fillMaxHeight().width(10.dp).background(cream).align(Alignment.CenterEnd))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(cream)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val headline = when {
                config.customTag.isNotBlank() -> config.customTag.trim()
                config.showAddress -> location.primaryPlaceTitle
                else -> "GeoSnap Memory"
            }
            Text(
                text = headline,
                color = Color(0xFF111827),
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (config.showAddress) {
                Text(
                    text = location.detailedAddressLine,
                    color = Color(0xFF475569),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val meta = buildList {
                if (config.showDateTime) add("${dateTime.dateFormatted} • ${dateTime.timeFormatted}")
                if (config.showCoordinates) add(location.formatCoordinatesShort())
            }.joinToString("  |  ")
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    color = Color(0xFFB45309),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
