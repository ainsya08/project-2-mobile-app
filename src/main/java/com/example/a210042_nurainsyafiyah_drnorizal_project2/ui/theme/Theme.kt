package com.example.a210042_nurainsyafiyah_drnorizal_project2.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class AppColors(
    val gradientStart: Color, val gradientEnd: Color,
    val bgTop: Color, val bgCard: Color, val bgCardHi: Color,
    val textMain: Color, val textMuted: Color,
    val accentGreen: Color, val isDark: Boolean
)

val DarkAppColors = AppColors(
    gradientStart = DarkGradientStart, gradientEnd = DarkGradientEnd,
    bgTop = DarkBgTop, bgCard = DarkBgCard, bgCardHi = DarkBgCardHi,
    textMain = DarkTextMain, textMuted = DarkTextMuted,
    accentGreen = DarkAccentGreen, isDark = true
)

val LightAppColors = AppColors(
    gradientStart = LightGradientStart, gradientEnd = LightGradientEnd,
    bgTop = LightBgTop, bgCard = LightBgCard, bgCardHi = LightBgCardHi,
    textMain = LightTextMain, textMuted = LightTextMuted,
    accentGreen = LightAccentGreen, isDark = false
)

val LocalAppColors = staticCompositionLocalOf { DarkAppColors }

@Composable
fun AppTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    val colors = if (darkTheme) DarkAppColors else LightAppColors
    val scheme = if (darkTheme) darkColorScheme(
        primary = colors.gradientStart, secondary = colors.gradientEnd,
        background = colors.bgTop, surface = colors.bgCard,
        onBackground = colors.textMain, onSurface = colors.textMain
    ) else lightColorScheme(
        primary = colors.gradientStart, secondary = colors.gradientEnd,
        background = colors.bgTop, surface = colors.bgCard,
        onBackground = colors.textMain, onSurface = colors.textMain
    )
    CompositionLocalProvider(LocalAppColors provides colors) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}