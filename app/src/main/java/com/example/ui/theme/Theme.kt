package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val GeoSnapDarkColorScheme = darkColorScheme(
    primary = SunburstAmber,
    onPrimary = OnSunburstAmber,
    primaryContainer = SunburstAmberContainer,
    onPrimaryContainer = SunburstAmberLight,
    secondary = TelemetryCyan,
    onSecondary = OnTelemetryCyan,
    secondaryContainer = TelemetryCyanContainer,
    onSecondaryContainer = TelemetryCyan,
    tertiary = SnapCoral,
    onTertiary = InkPrimary,
    background = ObsidianBlack,
    onBackground = InkPrimary,
    surface = ObsidianSurface,
    onSurface = InkPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = InkSecondary,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    outline = OutlineSubtle,
    outlineVariant = GlassBorder,
    error = SnapCoral,
    onError = InkPrimary,
)

@Composable
fun GeoSnapTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = GeoSnapDarkColorScheme,
        typography = GeoSnapTypography,
        content = content,
    )
}
