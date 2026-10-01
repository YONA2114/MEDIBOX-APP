package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val DarkColorScheme = darkColorScheme(
    primary = TealPrimaryLight,
    onPrimary = Color.Black,
    primaryContainer = TealPrimaryDark,
    onPrimaryContainer = Color.White,
    secondary = BleBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF1E3A8A),
    tertiary = AmberWarning,
    background = BackgroundDark,
    surface = SurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onBackground = OnSurfaceDark,
    onSurface = OnSurfaceDark,
    onSurfaceVariant = OnSurfaceSubtleDark,
    outline = OutlineDark
)

private val LightColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCEDF2),
    onPrimaryContainer = TealPrimaryDark,
    secondary = BleBlue,
    onSecondary = Color.White,
    secondaryContainer = BleBlueContainer,
    tertiary = AmberWarning,
    background = BackgroundLight,
    surface = SurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onBackground = OnSurfaceLight,
    onSurface = OnSurfaceLight,
    onSurfaceVariant = OnSurfaceSubtleLight,
    outline = OutlineLight
)

// Section 10 & 15: High Contrast Mode (WCAG AAA)
private val HighContrastColorScheme = lightColorScheme(
    primary = Color(0xFF003840),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF002229),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF002A7A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF00194A),
    tertiary = Color(0xFF8A4600),
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFEEEEEE),
    onBackground = Color(0xFF000000),
    onSurface = Color(0xFF000000),
    onSurfaceVariant = Color(0xFF111111),
    outline = Color(0xFF000000)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    highContrast: Boolean = false,
    largeText: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        highContrast -> HighContrastColorScheme
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    // Scale typography if large text mode is enabled
    val baseScale = if (largeText) 1.22f else 1.0f
    val customTypography = Typography(
        headlineLarge = Typography.headlineLarge.copy(fontSize = (Typography.headlineLarge.fontSize.value * baseScale).sp),
        headlineMedium = Typography.headlineMedium.copy(fontSize = (Typography.headlineMedium.fontSize.value * baseScale).sp),
        headlineSmall = Typography.headlineSmall.copy(fontSize = (Typography.headlineSmall.fontSize.value * baseScale).sp),
        titleLarge = Typography.titleLarge.copy(fontSize = (Typography.titleLarge.fontSize.value * baseScale).sp),
        titleMedium = Typography.titleMedium.copy(fontSize = (Typography.titleMedium.fontSize.value * baseScale).sp),
        titleSmall = Typography.titleSmall.copy(fontSize = (Typography.titleSmall.fontSize.value * baseScale).sp),
        bodyLarge = Typography.bodyLarge.copy(fontSize = (Typography.bodyLarge.fontSize.value * baseScale).sp),
        bodyMedium = Typography.bodyMedium.copy(fontSize = (Typography.bodyMedium.fontSize.value * baseScale).sp),
        bodySmall = Typography.bodySmall.copy(fontSize = (Typography.bodySmall.fontSize.value * baseScale).sp),
        labelLarge = Typography.labelLarge.copy(fontSize = (Typography.labelLarge.fontSize.value * baseScale).sp),
        labelMedium = Typography.labelMedium.copy(fontSize = (Typography.labelMedium.fontSize.value * baseScale).sp),
        labelSmall = Typography.labelSmall.copy(fontSize = (Typography.labelSmall.fontSize.value * baseScale).sp)
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = customTypography,
        content = content
    )
}
