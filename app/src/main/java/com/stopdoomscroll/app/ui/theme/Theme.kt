package com.stopdoomscroll.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val CalmBackground = Color(0xFF0A0F1C)
val CalmSurface = Color(0xFF131B2E)
val CalmSurfaceVariant = Color(0xFF1B2640)
val CalmPrimary = Color(0xFF67D5C4)
val CalmOnPrimary = Color(0xFF042622)
val CalmSecondary = Color(0xFF8EA5F8)
val CalmOnSecondary = Color(0xFF0E1B47)
val CalmTextPrimary = Color(0xFFECF2FF)
val CalmTextSecondary = Color(0xFF9AA8C7)
val CalmOutline = Color(0xFF2B395B)
val CalmSuccess = Color(0xFF5FD39E)
val CalmWarning = Color(0xFFF5B971)

private val StopDoomscrollColorScheme = darkColorScheme(
    primary = CalmPrimary,
    onPrimary = CalmOnPrimary,
    primaryContainer = Color(0xFF163C38),
    onPrimaryContainer = Color(0xFFBDF5EC),
    secondary = CalmSecondary,
    onSecondary = CalmOnSecondary,
    secondaryContainer = Color(0xFF1E2B57),
    onSecondaryContainer = Color(0xFFD7E1FF),
    background = CalmBackground,
    onBackground = CalmTextPrimary,
    surface = CalmSurface,
    onSurface = CalmTextPrimary,
    surfaceVariant = CalmSurfaceVariant,
    onSurfaceVariant = CalmTextSecondary,
    outline = CalmOutline,
)

private val StopDoomscrollTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 30.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Medium,
    ),
    bodyLarge = TextStyle(
        fontSize = 16.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium,
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
    ),
)

@Composable
fun StopDoomscrollTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = StopDoomscrollColorScheme,
        typography = StopDoomscrollTypography,
        content = content,
    )
}
