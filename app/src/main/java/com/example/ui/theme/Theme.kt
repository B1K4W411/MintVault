package com.example.ui.theme

import android.app.Activity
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

val LocalAppThemePreset = staticCompositionLocalOf { AppThemePreset.OBSIDIAN_MINT }

private fun buildColorScheme(preset: AppThemePreset): ColorScheme {
    return if (preset.isDark) {
        darkColorScheme(
            primary = preset.primary,
            onPrimary = preset.onPrimary,
            primaryContainer = preset.primaryContainer,
            onPrimaryContainer = preset.onPrimaryContainer,
            secondary = preset.secondary,
            onSecondary = preset.onPrimary,
            secondaryContainer = preset.secondaryContainer,
            onSecondaryContainer = preset.secondary,
            tertiary = WarmAmberWarning,
            onTertiary = preset.background,
            tertiaryContainer = AmberDarkContainer,
            onTertiaryContainer = WarmAmberWarning,
            error = CoralCrimsonDanger,
            onError = Color.White,
            errorContainer = DangerDarkContainer,
            onErrorContainer = CoralCrimsonDanger,
            background = preset.background,
            onBackground = preset.onBackground,
            surface = preset.surface,
            onSurface = preset.onBackground,
            surfaceVariant = preset.surfaceVariant,
            onSurfaceVariant = preset.onSurfaceVariant,
            surfaceContainerLowest = preset.background,
            surfaceContainerLow = preset.surface,
            surfaceContainer = preset.surfaceVariant,
            surfaceContainerHigh = preset.surfaceElevated,
            outline = preset.outline,
            outlineVariant = preset.outline.copy(alpha = 0.55f)
        )
    } else {
        lightColorScheme(
            primary = preset.primary,
            onPrimary = preset.onPrimary,
            primaryContainer = preset.primaryContainer,
            onPrimaryContainer = preset.onPrimaryContainer,
            secondary = preset.secondary,
            onSecondary = Color.White,
            secondaryContainer = preset.secondaryContainer,
            onSecondaryContainer = preset.secondary,
            tertiary = Color(0xFFD97706),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFFEF3C7),
            onTertiaryContainer = Color(0xFF92400E),
            error = Color(0xFFDC2626),
            onError = Color.White,
            errorContainer = Color(0xFFFEE2E2),
            onErrorContainer = Color(0xFF991B1B),
            background = preset.background,
            onBackground = preset.onBackground,
            surface = preset.surface,
            onSurface = preset.onBackground,
            surfaceVariant = preset.surfaceVariant,
            onSurfaceVariant = preset.onSurfaceVariant,
            surfaceContainerLowest = preset.surface,
            surfaceContainerLow = preset.background,
            surfaceContainer = preset.surfaceVariant,
            surfaceContainerHigh = preset.surfaceElevated,
            outline = preset.outline,
            outlineVariant = preset.outline.copy(alpha = 0.65f)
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
    themePreset: AppThemePreset = AppThemePreset.OBSIDIAN_MINT,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !themePreset.isDark
                    isAppearanceLightNavigationBars = !themePreset.isDark
                }
            }
        }
    }

    CompositionLocalProvider(LocalAppThemePreset provides themePreset) {
        MaterialTheme(
            colorScheme = buildColorScheme(themePreset),
            typography = MintVaultTypography,
            shapes = MintVaultShapes,
            content = content
        )
    }
}
