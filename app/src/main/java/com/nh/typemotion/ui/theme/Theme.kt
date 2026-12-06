package com.nh.typemotion.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object TypeMotionColors {
    val White = Color(0xFFFFFFFF)
    val Black = Color(0xFF0A0A0A)
    val SecondarySurface = Color(0xFFF4F4F6)
    val CardBorder = Color(0xFFE4E4E7)
    val MutedText = Color(0xFF52525B)
    val SubtleText = Color(0xFF71717A)
    val PreviewDark = Color(0xFF09090B)
    val AccentDanger = Color(0xFFDC2626)
    val AccentSuccess = Color(0xFF16A34A)
}

private val LightColors = lightColorScheme(
    primary = TypeMotionColors.Black,
    onPrimary = TypeMotionColors.White,
    secondary = Color(0xFF27272A),
    onSecondary = TypeMotionColors.White,
    background = TypeMotionColors.White,
    onBackground = TypeMotionColors.Black,
    surface = TypeMotionColors.White,
    onSurface = TypeMotionColors.Black,
    surfaceVariant = TypeMotionColors.SecondarySurface,
    onSurfaceVariant = TypeMotionColors.MutedText,
    outline = TypeMotionColors.CardBorder
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun TypeMotionTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = AppTypography,
        content = content
    )
}
