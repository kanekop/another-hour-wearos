package com.kaneko.anotherhourowearos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material.Colors
import androidx.wear.compose.material.MaterialTheme

/**
 * Another Hour の色・寸法デザイントークン
 * index.html の CSS 設計を Compose に移植
 */

// ============================================================
// Color Palette
// ============================================================

object AnotherHourColors {
    // Designed Period / Night (Light Theme)
    val bgLight = Color(0xFFFAFAF7)        // paper white
    val inkLight = Color(0xFF1A1A1A)       // near black
    val inkSoftLight = Color(0xFF525252)   // mid gray
    val inkFaintLight = Color(0xFFA0A0A0)  // light gray
    val accentLight = Color(0xFFC8322B)    // vermilion red

    // Another Hour (Dark Theme)
    val bgDark = Color(0xFF0F0F0E)         // deep ink
    val inkDark = Color(0xFFFAFAF7)        // paper white
    val inkSoftDark = Color(0xFFC4C4C0)    // off white
    val inkFaintDark = Color(0xFF6B6B66)   // mid gray
    val accentDark = Color(0xFFE63946)     // bright red
}

// ============================================================
// Material Theme Colors (Wear OS)
// ============================================================

@Composable
fun AnotherHourTheme(
    isAnotherHour: Boolean = false,
    content: @Composable () -> Unit
) {
    val colors = if (isAnotherHour) {
        Colors(
            primary = AnotherHourColors.accentDark,
            primaryVariant = AnotherHourColors.inkSoftDark,
            secondary = AnotherHourColors.inkDark,
            secondaryVariant = AnotherHourColors.inkFaintDark,
            background = AnotherHourColors.bgDark,
            surface = AnotherHourColors.bgDark,
            error = AnotherHourColors.accentDark,
            onPrimary = AnotherHourColors.bgDark,
            onSecondary = AnotherHourColors.bgDark,
            onBackground = AnotherHourColors.inkDark,
            onSurface = AnotherHourColors.inkDark
        )
    } else {
        Colors(
            primary = AnotherHourColors.accentLight,
            primaryVariant = AnotherHourColors.inkSoftLight,
            secondary = AnotherHourColors.inkLight,
            secondaryVariant = AnotherHourColors.inkFaintLight,
            background = AnotherHourColors.bgLight,
            surface = AnotherHourColors.bgLight,
            error = AnotherHourColors.accentLight,
            onPrimary = AnotherHourColors.bgLight,
            onSecondary = AnotherHourColors.bgLight,
            onBackground = AnotherHourColors.inkLight,
            onSurface = AnotherHourColors.inkLight
        )
    }

    MaterialTheme(colors = colors, content = content)
}

// ============================================================
// Size Tokens
// ============================================================

object AnotherHourSizes {
    val clockRadius = 180.dp         // SVG viewBox 200x200 → DP scale
    val centerDotRadius = 3.dp
    val hourHandStrokeWidth = 3.5.dp
    val minuteHandStrokeWidth = 2.dp
    val secondHandStrokeWidth = 0.8.dp
    val tickStrokeWidth = 0.5.dp
}

// ============================================================
// Animation Tokens
// ============================================================

object AnotherHourAnimations {
    const val PHASE_TRANSITION_MS = 1800  // cubic-bezier(0.4, 0, 0.2, 1)
}

// ============================================================
// Local Compositions (for custom theme access)
// ============================================================

data class AnotherHourThemeData(
    val isAnotherHour: Boolean,
    val bgColor: Color,
    val inkColor: Color,
    val inkSoftColor: Color,
    val inkFaintColor: Color,
    val accentColor: Color
)

val LocalAnotherHourTheme = staticCompositionLocalOf<AnotherHourThemeData> {
    error("AnotherHourTheme not provided")
}

@Composable
fun AnotherHourThemeProvider(
    isAnotherHour: Boolean,
    content: @Composable () -> Unit
) {
    val themeData = if (isAnotherHour) {
        AnotherHourThemeData(
            isAnotherHour = true,
            bgColor = AnotherHourColors.bgDark,
            inkColor = AnotherHourColors.inkDark,
            inkSoftColor = AnotherHourColors.inkSoftDark,
            inkFaintColor = AnotherHourColors.inkFaintDark,
            accentColor = AnotherHourColors.accentDark
        )
    } else {
        AnotherHourThemeData(
            isAnotherHour = false,
            bgColor = AnotherHourColors.bgLight,
            inkColor = AnotherHourColors.inkLight,
            inkSoftColor = AnotherHourColors.inkSoftLight,
            inkFaintColor = AnotherHourColors.inkFaintLight,
            accentColor = AnotherHourColors.accentLight
        )
    }

    CompositionLocalProvider(LocalAnotherHourTheme provides themeData) {
        content()
    }
}
