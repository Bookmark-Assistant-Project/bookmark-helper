package com.yunqian.bookmark.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class AppTheme { Light, Dark, SystemDefault }

val LocalAppTheme = compositionLocalOf { AppTheme.SystemDefault }
val LocalAccentColor = compositionLocalOf { Color.Unspecified }

// ═══════════════════════════════════════════════════════════════
// Accent Color Themes
// ═══════════════════════════════════════════════════════════════

data class AccentTheme(
    val name: String,
    val label: String,
    val color: Color,
)

val AccentThemes = listOf(
    AccentTheme("default", "深邃蓝", DeepBlue),
    AccentTheme("emerald", "翡翠绿", Color(0xFF10B981)),
    AccentTheme("violet", "紫罗兰", Color(0xFF8B5CF6)),
    AccentTheme("rose", "玫瑰红", Color(0xFFF43F5E)),
    AccentTheme("amber", "琥珀橙", Color(0xFFF59E0B)),
    AccentTheme("cyan", "青碧", Color(0xFF06B6D4)),
    AccentTheme("indigo", "靛蓝", Color(0xFF6366F1)),
    AccentTheme("teal", "水鸭绿", Color(0xFF14B8A6)),
)

fun accentColorByName(name: String): Color {
    return AccentThemes.find { it.name == name }?.color ?: Color.Unspecified
}

// ═══════════════════════════════════════════════════════════════
// Custom Color Schemes — Deep Blue Design System
// ═══════════════════════════════════════════════════════════════

private val LightColorScheme = lightColorScheme(
    primary = DeepBlue,
    onPrimary = PureSurface,
    primaryContainer = DeepBlueLight,
    onPrimaryContainer = CharcoalInk,
    secondary = MutedSteel,
    onSecondary = PureSurface,
    secondaryContainer = FrostTint,
    onSecondaryContainer = CharcoalInk,
    tertiary = SuccessMoss,
    onTertiary = PureSurface,
    background = SnowCanvas,
    onBackground = CharcoalInk,
    surface = PureSurface,
    onSurface = CharcoalInk,
    surfaceVariant = FrostTint,
    onSurfaceVariant = MutedSteel,
    outline = WhisperBorder,
    outlineVariant = FrostTint,
    error = ErrorCoral,
    onError = PureSurface,
    errorContainer = ErrorCoral.copy(alpha = 0.12f),
    onErrorContainer = CharcoalInk,
    inverseSurface = CharcoalInk,
    inverseOnSurface = SnowText,
    inversePrimary = DeepBlueDark,
    surfaceTint = DeepBlue,
)

private val DarkColorScheme = darkColorScheme(
    primary = DeepBlueDark,
    onPrimary = DeepCharcoal,
    primaryContainer = DeepBlueGlow,
    onPrimaryContainer = SnowText,
    secondary = MutedSilver,
    onSecondary = DeepCharcoal,
    secondaryContainer = DarkTint,
    onSecondaryContainer = SnowText,
    tertiary = SuccessBright,
    onTertiary = DeepCharcoal,
    background = DeepCharcoal,
    onBackground = SnowText,
    surface = ElevatedSurface,
    onSurface = SnowText,
    surfaceVariant = DarkTint,
    onSurfaceVariant = MutedSilver,
    outline = DimBorder,
    outlineVariant = DarkTint,
    error = ErrorBright,
    onError = DeepCharcoal,
    errorContainer = ErrorBright.copy(alpha = 0.12f),
    onErrorContainer = SnowText,
    inverseSurface = SnowText,
    inverseOnSurface = DeepCharcoal,
    inversePrimary = DeepBlue,
    surfaceTint = DeepBlueDark,
)

// ═══════════════════════════════════════════════════════════════
// Theme Composable
// ═══════════════════════════════════════════════════════════════

@Composable
fun BookmarkHelperTheme(
    appTheme: AppTheme = AppTheme.SystemDefault,
    accentColor: Color = Color.Unspecified,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (appTheme) {
        AppTheme.Light -> false
        AppTheme.Dark -> true
        AppTheme.SystemDefault -> systemDark
    }

    // On Android 12+ with dynamic color enabled, we blend dynamic colors with our
    // custom Deep Blue system. For older devices or when dynamic color is unavailable,
    // we use our hand-crafted schemes exclusively.
    val baseScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (isDark) dynamicDarkColorScheme(LocalContext.current) else dynamicLightColorScheme(LocalContext.current)
    } else {
        if (isDark) DarkColorScheme else LightColorScheme
    }

    val colorScheme = baseScheme.copy(
        primary = if (accentColor != Color.Unspecified) accentColor else baseScheme.primary,
        primaryContainer = if (accentColor != Color.Unspecified) accentColor.copy(alpha = 0.12f) else baseScheme.primaryContainer,
        onPrimary = if (accentColor != Color.Unspecified) {
            if (isDark) DeepCharcoal else PureSurface
        } else baseScheme.onPrimary,
        secondary = if (accentColor != Color.Unspecified) accentColor.copy(alpha = 0.8f) else baseScheme.secondary,
        secondaryContainer = if (accentColor != Color.Unspecified) accentColor.copy(alpha = 0.12f) else baseScheme.secondaryContainer,
        // Ensure our custom colors are always applied on top
        background = if (isDark) DeepCharcoal else SnowCanvas,
        surface = if (isDark) ElevatedSurface else PureSurface,
        surfaceVariant = if (isDark) DarkTint else FrostTint,
        onSurface = if (isDark) SnowText else CharcoalInk,
        onSurfaceVariant = if (isDark) MutedSilver else MutedSteel,
        outline = if (isDark) DimBorder else WhisperBorder,
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDark
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}
