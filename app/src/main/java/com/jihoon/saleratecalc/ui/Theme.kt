package com.jihoon.saleratecalc.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// 깔끔한 미래형 네온 테마: 짙은 남색 바탕 + 시안/민트 포인트
private val DarkColors = darkColorScheme(
    primary = Color(0xFF4DE3FF),
    onPrimary = Color(0xFF00202B),
    primaryContainer = Color(0xFF0E3A4D),
    onPrimaryContainer = Color(0xFFBDF3FF),
    secondary = Color(0xFF62F0B5),
    onSecondary = Color(0xFF003825),
    secondaryContainer = Color(0xFF124D3B),
    onSecondaryContainer = Color(0xFFB6FFDD),
    tertiary = Color(0xFFFFC857),
    onTertiary = Color(0xFF3C2A00),
    background = Color(0xFF070B16),
    onBackground = Color(0xFFE6ECFF),
    surface = Color(0xFF111729),
    onSurface = Color(0xFFE6ECFF),
    surfaceVariant = Color(0xFF1B2440),
    onSurfaceVariant = Color(0xFFB7C4E6),
    outline = Color(0xFF4B5A86),
    error = Color(0xFFFF8A9B)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF0066CC),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6E7FF),
    onPrimaryContainer = Color(0xFF001B3D),
    secondary = Color(0xFF00796B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFB9F2E6),
    onSecondaryContainer = Color(0xFF00201A),
    tertiary = Color(0xFF7A5900),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF2F6FF),
    onBackground = Color(0xFF0B1224),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0B1224),
    surfaceVariant = Color(0xFFE3EAF9),
    onSurfaceVariant = Color(0xFF2B3552),
    outline = Color(0xFF6B7BA6),
    error = Color(0xFFB3261E)
)

// 50대 사용자도 한눈에 읽기 쉽게 기본 글자를 크게
private val AppTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 42.sp,
        lineHeight = 48.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.Bold
    ),
    titleLarge = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold
    ),
    titleMedium = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontSize = 18.sp,
        lineHeight = 26.sp
    ),
    bodyMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    labelLarge = TextStyle(
        fontSize = 17.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.Medium
    )
)

@Composable
fun SaleRateTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        content = content
    )
}
