package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val LocalAppThemeMode = staticCompositionLocalOf { AppThemeMode.DARK }
val LocalAppAccentColor = staticCompositionLocalOf { AppAccentColor.MINT }
val LocalIsDarkTheme = staticCompositionLocalOf { true }
val LocalAppThemePreset = staticCompositionLocalOf { AppThemePreset.OBSIDIAN_MINT }

private fun buildColorScheme(
    surfacePalette: ThemeSurfacePalette,
    accentColor: AppAccentColor
): ColorScheme {
    val accent = accentColor.tokensFor(surfacePalette.isDark)
    return if (surfacePalette.isDark) {
        darkColorScheme(
            primary = accent.primary,
            onPrimary = accent.onPrimary,
            primaryContainer = accent.primaryContainer,
            onPrimaryContainer = accent.onPrimaryContainer,
            secondary = accent.secondary,
            onSecondary = accent.onPrimary,
            secondaryContainer = accent.secondaryContainer,
            onSecondaryContainer = accent.secondary,
            tertiary = WarmAmberWarning,
            onTertiary = surfacePalette.background,
            tertiaryContainer = AmberDarkContainer,
            onTertiaryContainer = WarmAmberWarning,
            error = CoralCrimsonDanger,
            onError = Color.White,
            errorContainer = DangerDarkContainer,
            onErrorContainer = CoralCrimsonDanger,
            background = surfacePalette.background,
            onBackground = surfacePalette.onBackground,
            surface = surfacePalette.surface,
            onSurface = surfacePalette.onBackground,
            surfaceVariant = surfacePalette.surfaceVariant,
            onSurfaceVariant = surfacePalette.onSurfaceVariant,
            surfaceContainerLowest = surfacePalette.background,
            surfaceContainerLow = surfacePalette.surface,
            surfaceContainer = surfacePalette.surfaceVariant,
            surfaceContainerHigh = surfacePalette.surfaceElevated,
            outline = surfacePalette.outline,
            outlineVariant = surfacePalette.outline.copy(alpha = 0.55f)
        )
    } else {
        lightColorScheme(
            primary = accent.primary,
            onPrimary = accent.onPrimary,
            primaryContainer = accent.primaryContainer,
            onPrimaryContainer = accent.onPrimaryContainer,
            secondary = accent.secondary,
            onSecondary = Color.White,
            secondaryContainer = accent.secondaryContainer,
            onSecondaryContainer = accent.secondary,
            tertiary = Color(0xFFD97706),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFFEF3C7),
            onTertiaryContainer = Color(0xFF92400E),
            error = Color(0xFFDC2626),
            onError = Color.White,
            errorContainer = Color(0xFFFEE2E2),
            onErrorContainer = Color(0xFF991B1B),
            background = surfacePalette.background,
            onBackground = surfacePalette.onBackground,
            surface = surfacePalette.surface,
            onSurface = surfacePalette.onBackground,
            surfaceVariant = surfacePalette.surfaceVariant,
            onSurfaceVariant = surfacePalette.onSurfaceVariant,
            surfaceContainerLowest = surfacePalette.surface,
            surfaceContainerLow = surfacePalette.background,
            surfaceContainer = surfacePalette.surfaceVariant,
            surfaceContainerHigh = surfacePalette.surfaceElevated,
            outline = surfacePalette.outline,
            outlineVariant = surfacePalette.outline.copy(alpha = 0.65f)
        )
    }
}

val MintVaultShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MintVaultTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    accentColor: AppAccentColor = AppAccentColor.MINT,
    content: @Composable () -> Unit
) {
    val systemIsDark = isSystemInDarkTheme()
    val surfacePalette = themeMode.resolveSurfacePalette(systemIsDark)
    val isDark = surfacePalette.isDark
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalAppThemeMode provides themeMode,
        LocalAppAccentColor provides accentColor,
        LocalIsDarkTheme provides isDark
    ) {
        MaterialTheme(
            colorScheme = buildColorScheme(surfacePalette, accentColor),
            typography = MintVaultTypography,
            shapes = MintVaultShapes,
            content = content
        )
    }
}
