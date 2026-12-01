package com.stopdoomscroll.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val OledBlack = Color(0xFF000000)
val SurfaceElevated = Color(0xFF0B0B0B)
val SurfaceSubtle = Color(0xFF141414)
val BorderHairline = Color(0xFF1E1E1E)
val BorderSubtle = Color(0xFF2C2C2C)
val InkPrimary = Color(0xFFF5F5F5)
val InkSecondary = Color(0xFF8A8A8A)
val InkMuted = Color(0xFF525252)
val AccentWhite = Color(0xFFFFFFFF)
val StatusActive = Color(0xFF4ADE80)
val StatusInactive = Color(0xFFE5A93C)

private val MonochromeOledScheme = darkColorScheme(
    primary = AccentWhite,
    onPrimary = OledBlack,
    primaryContainer = SurfaceSubtle,
    onPrimaryContainer = InkPrimary,
    secondary = Color(0xFFD4D4D4),
    onSecondary = OledBlack,
    secondaryContainer = SurfaceSubtle,
    onSecondaryContainer = InkPrimary,
    background = OledBlack,
    onBackground = InkPrimary,
    surface = SurfaceElevated,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceSubtle,
    onSurfaceVariant = InkSecondary,
    outline = BorderHairline,
    outlineVariant = BorderSubtle,
)

private val MinimalTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 30.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = (-0.8).sp,
    ),
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = (-0.5).sp,
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.4).sp,
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = (-0.2).sp,
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal,
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = (-0.1).sp,
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal,
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.8.sp,
    ),
)

@Composable
fun StopDoomscrollTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = MonochromeOledScheme,
        typography = MinimalTypography,
        content = content,
    )
}
