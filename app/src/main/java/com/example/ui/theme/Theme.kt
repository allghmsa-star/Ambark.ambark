package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val AppDarkColorScheme = darkColorScheme(
    primary = PrimaryCyan,
    onPrimary = NavyBgDeep,
    primaryContainer = CarrierCardEnd,
    onPrimaryContainer = TextPrimary,
    secondary = BarcodeCardStart,
    onSecondary = NavyBgDeep,
    tertiary = LibyanaAccent,
    onTertiary = TextPrimary,
    background = NavyBgDeep,
    onBackground = TextPrimary,
    surface = NavySurface,
    onSurface = TextPrimary,
    surfaceVariant = NavySurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = NavyBorder,
    error = StatusError,
    onError = NavyBgDeep
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LibyaRechargeTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AppDarkColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
