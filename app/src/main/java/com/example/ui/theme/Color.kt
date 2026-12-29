package com.example.ui.theme

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.example.R

// Shared semantic constants & curated chart palette
val WarmAmberWarning = Color(0xFFFFB547)
val AmberDarkContainer = Color(0xFF3A2A10)

val CoralCrimsonDanger = Color(0xFFFF5C77)
val DangerDarkContainer = Color(0xFF3B151E)

// Default Dark Wealth Studio tokens (used as baseline & previews)
val ObsidianBg = Color(0xFF0B0E11)
val GraphiteSurface = Color(0xFF151A21)
val SlateSurface = Color(0xFF1E2530)
val ElevatedSlate = Color(0xFF252E3C)
val HairlineBorder = Color(0xFF2A3342)

val MintPrimary = Color(0xFF2CE59B)
val MintDarkContainer = Color(0xFF103B2B)
val MintOnDarkContainer = Color(0xFF8EF4C8)

val IceTealSecondary = Color(0xFF5CE1E6)
val TealDarkContainer = Color(0xFF13363B)

val CrispOffWhite = Color(0xFFF4F7FA)
val SoftSilver = Color(0xFFC5D0DE)
val MutedSlate = Color(0xFF8E9BAE)

val ChartPalette = listOf(
    Color(0xFF2CE59B), // Electric Mint
    Color(0xFF5CE1E6), // Ice Teal
    Color(0xFF7B8BFF), // Periwinkle Indigo
    Color(0xFFFFB547), // Warm Amber
    Color(0xFFFF6B9D), // Rose Coral
    Color(0xFFA78BFA), // Soft Violet
    Color(0xFF38BDF8), // Sky Cyan
    Color(0xFFF472B6)  // Neon Pink
)

data class ThemeSurfacePalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val surfaceElevated: Color,
    val outline: Color,
    val onBackground: Color,
    val onSurfaceVariant: Color
)

enum class AppThemeMode(
    val key: String,
    @param:StringRes val labelResId: Int,
    @param:StringRes val subtitleResId: Int,
    val previewBg: Color,
    val previewCard: Color,
    val isDarkModeDefault: Boolean?
) {
    SYSTEM(
        key = "system",
        labelResId = R.string.theme_mode_system,
        subtitleResId = R.string.theme_mode_system_sub,
        previewBg = Color(0xFF151A21),
        previewCard = Color(0xFFF4F6F8),
        isDarkModeDefault = null
    ),
    LIGHT(
        key = "light",
        labelResId = R.string.theme_mode_light,
        subtitleResId = R.string.theme_mode_light_sub,
        previewBg = Color(0xFFF4F6F9),
        previewCard = Color(0xFFFFFFFF),
        isDarkModeDefault = false
    ),
    SOFT_LIGHT(
        key = "soft_light",
        labelResId = R.string.theme_mode_soft_light,
        subtitleResId = R.string.theme_mode_soft_light_sub,
        previewBg = Color(0xFFF6F1E8),
        previewCard = Color(0xFFFFFCF7),
        isDarkModeDefault = false
    ),
    DARK(
        key = "dark",
        labelResId = R.string.theme_mode_dark,
        subtitleResId = R.string.theme_mode_dark_sub,
        previewBg = Color(0xFF0B0E11),
        previewCard = Color(0xFF151A21),
        isDarkModeDefault = true
    ),
    AMOLED(
        key = "amoled",
        labelResId = R.string.theme_mode_amoled,
        subtitleResId = R.string.theme_mode_amoled_sub,
        previewBg = Color(0xFF000000),
        previewCard = Color(0xFF0D1014),
        isDarkModeDefault = true
    );

    fun resolveSurfacePalette(systemIsDark: Boolean): ThemeSurfacePalette {
        return when (this) {
            SYSTEM -> if (systemIsDark) DarkPalette else LightPalette
            LIGHT -> LightPalette
            SOFT_LIGHT -> SoftLightPalette
            DARK -> DarkPalette
            AMOLED -> AmoledPalette
        }
    }

    companion object {
        val LightPalette = ThemeSurfacePalette(
            isDark = false,
            background = Color(0xFFF4F6F9),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFE9EEF4),
            surfaceElevated = Color(0xFFDFE6EF),
            outline = Color(0xFFCCD5E0),
            onBackground = Color(0xFF101820),
            onSurfaceVariant = Color(0xFF52606D)
        )

        val SoftLightPalette = ThemeSurfacePalette(
            isDark = false,
            background = Color(0xFFF6F1E8),
            surface = Color(0xFFFFFCF7),
            surfaceVariant = Color(0xFFECE4D7),
            surfaceElevated = Color(0xFFE1D6C5),
            outline = Color(0xFFD2C4AF),
            onBackground = Color(0xFF231D16),
            onSurfaceVariant = Color(0xFF6B5D4D)
        )

        val DarkPalette = ThemeSurfacePalette(
            isDark = true,
            background = Color(0xFF0B0E11),
            surface = Color(0xFF151A21),
            surfaceVariant = Color(0xFF1E2530),
            surfaceElevated = Color(0xFF252E3C),
            outline = Color(0xFF2A3342),
            onBackground = Color(0xFFF4F7FA),
            onSurfaceVariant = Color(0xFF8E9BAE)
        )

        val AmoledPalette = ThemeSurfacePalette(
            isDark = true,
            background = Color(0xFF000000),
            surface = Color(0xFF0C0F13),
            surfaceVariant = Color(0xFF161B22),
            surfaceElevated = Color(0xFF1F2630),
            outline = Color(0xFF262E3A),
            onBackground = Color(0xFFF7FAFC),
            onSurfaceVariant = Color(0xFF94A1B2)
        )

        fun fromKey(key: String?): AppThemeMode? {
            return entries.firstOrNull { it.key == key }
        }
    }
}

data class AccentPaletteTokens(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val secondaryContainer: Color
)

enum class AppAccentColor(
    val key: String,
    @param:StringRes val labelResId: Int,
    val swatchColor: Color,
    val darkTokens: AccentPaletteTokens,
    val lightTokens: AccentPaletteTokens
) {
    MINT(
        key = "mint",
        labelResId = R.string.accent_mint,
        swatchColor = Color(0xFF2CE59B),
        darkTokens = AccentPaletteTokens(
            primary = Color(0xFF2CE59B),
            onPrimary = Color(0xFF071710),
            primaryContainer = Color(0xFF103B2B),
            onPrimaryContainer = Color(0xFF8EF4C8),
            secondary = Color(0xFF5CE1E6),
            secondaryContainer = Color(0xFF13363B)
        ),
        lightTokens = AccentPaletteTokens(
            primary = Color(0xFF0D9668),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFD3F5E7),
            onPrimaryContainer = Color(0xFF064E35),
            secondary = Color(0xFF0D9488),
            secondaryContainer = Color(0xFFCCFBF1)
        )
    ),
    SAPPHIRE(
        key = "sapphire",
        labelResId = R.string.accent_sapphire,
        swatchColor = Color(0xFF4DA6FF),
        darkTokens = AccentPaletteTokens(
            primary = Color(0xFF4DA6FF),
            onPrimary = Color(0xFF061326),
            primaryContainer = Color(0xFF123059),
            onPrimaryContainer = Color(0xFFB3D9FF),
            secondary = Color(0xFF38BDF8),
            secondaryContainer = Color(0xFF10334A)
        ),
        lightTokens = AccentPaletteTokens(
            primary = Color(0xFF1D6FE0),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFDCEBFF),
            onPrimaryContainer = Color(0xFF0B3573),
            secondary = Color(0xFF0284C7),
            secondaryContainer = Color(0xFFE0F2FE)
        )
    ),
    GOLD(
        key = "gold",
        labelResId = R.string.accent_gold,
        swatchColor = Color(0xFFF5C451),
        darkTokens = AccentPaletteTokens(
            primary = Color(0xFFF5C451),
            onPrimary = Color(0xFF1C1504),
            primaryContainer = Color(0xFF3D3011),
            onPrimaryContainer = Color(0xFFFFE194),
            secondary = Color(0xFF4ADE80),
            secondaryContainer = Color(0xFF143521)
        ),
        lightTokens = AccentPaletteTokens(
            primary = Color(0xFFB4780A),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFEF0C7),
            onPrimaryContainer = Color(0xFF5E3C00),
            secondary = Color(0xFF15803D),
            secondaryContainer = Color(0xFFDCFCE7)
        )
    ),
    ROSE(
        key = "rose",
        labelResId = R.string.accent_rose,
        swatchColor = Color(0xFFFF6B9D),
        darkTokens = AccentPaletteTokens(
            primary = Color(0xFFFF6B9D),
            onPrimary = Color(0xFF240712),
            primaryContainer = Color(0xFF4B182C),
            onPrimaryContainer = Color(0xFFFFBDD3),
            secondary = Color(0xFFA78BFA),
            secondaryContainer = Color(0xFF2B204A)
        ),
        lightTokens = AccentPaletteTokens(
            primary = Color(0xFFD12D6A),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFFE0EC),
            onPrimaryContainer = Color(0xFF6B0F33),
            secondary = Color(0xFF7C3AED),
            secondaryContainer = Color(0xFFEDE9FE)
        )
    ),
    VIOLET(
        key = "violet",
        labelResId = R.string.accent_violet,
        swatchColor = Color(0xFFA78BFA),
        darkTokens = AccentPaletteTokens(
            primary = Color(0xFFA78BFA),
            onPrimary = Color(0xFF170B33),
            primaryContainer = Color(0xFF2E1F59),
            onPrimaryContainer = Color(0xFFDDD6FE),
            secondary = Color(0xFF38BDF8),
            secondaryContainer = Color(0xFF123047)
        ),
        lightTokens = AccentPaletteTokens(
            primary = Color(0xFF6D28D9),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFEDE9FE),
            onPrimaryContainer = Color(0xFF3B0E80),
            secondary = Color(0xFF0284C7),
            secondaryContainer = Color(0xFFE0F2FE)
        )
    ),
    TEAL(
        key = "teal",
        labelResId = R.string.accent_teal,
        swatchColor = Color(0xFF2DD4BF),
        darkTokens = AccentPaletteTokens(
            primary = Color(0xFF2DD4BF),
            onPrimary = Color(0xFF05201D),
            primaryContainer = Color(0xFF0F3B36),
            onPrimaryContainer = Color(0xFF99F6E4),
            secondary = Color(0xFF60A5FA),
            secondaryContainer = Color(0xFF162C4E)
        ),
        lightTokens = AccentPaletteTokens(
            primary = Color(0xFF0F766E),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFCCFBF1),
            onPrimaryContainer = Color(0xFF0B423D),
            secondary = Color(0xFF2563EB),
            secondaryContainer = Color(0xFFDBEAFE)
        )
    ),
    CORAL(
        key = "coral",
        labelResId = R.string.accent_coral,
        swatchColor = Color(0xFFFF7F50),
        darkTokens = AccentPaletteTokens(
            primary = Color(0xFFFF7F50),
            onPrimary = Color(0xFF270F05),
            primaryContainer = Color(0xFF4A2011),
            onPrimaryContainer = Color(0xFFFFC9B5),
            secondary = Color(0xFFFBBF24),
            secondaryContainer = Color(0xFF3D2D0A)
        ),
        lightTokens = AccentPaletteTokens(
            primary = Color(0xFFC8461B),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFFE4D9),
            onPrimaryContainer = Color(0xFF681E07),
            secondary = Color(0xFFB45309),
            secondaryContainer = Color(0xFFFEF3C7)
        )
    ),
    INDIGO(
        key = "indigo",
        labelResId = R.string.accent_indigo,
        swatchColor = Color(0xFF818CF8),
        darkTokens = AccentPaletteTokens(
            primary = Color(0xFF818CF8),
            onPrimary = Color(0xFF0E1033),
            primaryContainer = Color(0xFF212559),
            onPrimaryContainer = Color(0xFFC7D2FE),
            secondary = Color(0xFF2CE59B),
            secondaryContainer = Color(0xFF103B2B)
        ),
        lightTokens = AccentPaletteTokens(
            primary = Color(0xFF4338CA),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFE0E7FF),
            onPrimaryContainer = Color(0xFF1E1B5E),
            secondary = Color(0xFF0D9668),
            secondaryContainer = Color(0xFFD3F5E7)
        )
    );

    fun tokensFor(isDark: Boolean): AccentPaletteTokens = if (isDark) darkTokens else lightTokens

    companion object {
        fun fromKey(key: String?): AppAccentColor? {
            return entries.firstOrNull { it.key == key }
        }
    }
}

enum class AppThemePreset(
    val key: String,
    val displayName: String,
    val subtitle: String,
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val surfaceElevated: Color,
    val outline: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val secondaryContainer: Color,
    val onBackground: Color,
    val onSurfaceVariant: Color
) {
    OBSIDIAN_MINT(
        key = "obsidian_mint",
        displayName = "Obsidian Mint",
        subtitle = "Charcoal & electric mint",
        isDark = true,
        background = Color(0xFF0B0E11),
        surface = Color(0xFF151A21),
        surfaceVariant = Color(0xFF1E2530),
        surfaceElevated = Color(0xFF252E3C),
        outline = Color(0xFF2A3342),
        primary = Color(0xFF2CE59B),
        onPrimary = Color(0xFF0B0E11),
        primaryContainer = Color(0xFF103B2B),
        onPrimaryContainer = Color(0xFF8EF4C8),
        secondary = Color(0xFF5CE1E6),
        secondaryContainer = Color(0xFF13363B),
        onBackground = Color(0xFFF4F7FA),
        onSurfaceVariant = Color(0xFF8E9BAE)
    ),
    MIDNIGHT_GOLD(
        key = "midnight_gold",
        displayName = "Midnight Gold",
        subtitle = "Obsidian & warm bullion",
        isDark = true,
        background = Color(0xFF0D0C0B),
        surface = Color(0xFF181614),
        surfaceVariant = Color(0xFF24211D),
        surfaceElevated = Color(0xFF2E2923),
        outline = Color(0xFF3A342C),
        primary = Color(0xFFF5C451),
        onPrimary = Color(0xFF14110A),
        primaryContainer = Color(0xFF3D3011),
        onPrimaryContainer = Color(0xFFFFE194),
        secondary = Color(0xFF4ADE80),
        secondaryContainer = Color(0xFF143521),
        onBackground = Color(0xFFFAF6EE),
        onSurfaceVariant = Color(0xFFA89F91)
    ),
    CYBER_SAPPHIRE(
        key = "cyber_sapphire",
        displayName = "Cyber Sapphire",
        subtitle = "Deep navy & electric blue",
        isDark = true,
        background = Color(0xFF070C17),
        surface = Color(0xFF101829),
        surfaceVariant = Color(0xFF18233A),
        surfaceElevated = Color(0xFF202F4D),
        outline = Color(0xFF293B5F),
        primary = Color(0xFF4DA6FF),
        onPrimary = Color(0xFF06101F),
        primaryContainer = Color(0xFF123059),
        onPrimaryContainer = Color(0xFFB3D9FF),
        secondary = Color(0xFF38E8C6),
        secondaryContainer = Color(0xFF103833),
        onBackground = Color(0xFFF0F5FF),
        onSurfaceVariant = Color(0xFF8CA0C4)
    ),
    VELVET_ROSE(
        key = "velvet_rose",
        displayName = "Velvet Rose",
        subtitle = "Dark plum & coral rose",
        isDark = true,
        background = Color(0xFF110B12),
        surface = Color(0xFF1C141E),
        surfaceVariant = Color(0xFF281D2B),
        surfaceElevated = Color(0xFF342638),
        outline = Color(0xFF433148),
        primary = Color(0xFFFF6B9D),
        onPrimary = Color(0xFF1E0912),
        primaryContainer = Color(0xFF4B182C),
        onPrimaryContainer = Color(0xFFFFBDD3),
        secondary = Color(0xFFA78BFA),
        secondaryContainer = Color(0xFF2B204A),
        onBackground = Color(0xFFFAF2F7),
        onSurfaceVariant = Color(0xFFB39AB8)
    ),
    EMERALD_PAPER(
        key = "emerald_paper",
        displayName = "Emerald Paper",
        subtitle = "Crisp light & forest green",
        isDark = false,
        background = Color(0xFFF4F6F3),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFE9EEEA),
        surfaceElevated = Color(0xFFDCE5DF),
        outline = Color(0xFFD0DBD4),
        primary = Color(0xFF0E9F6E),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFD5F5E7),
        onPrimaryContainer = Color(0xFF064E37),
        secondary = Color(0xFF0D9488),
        secondaryContainer = Color(0xFFCCFBF1),
        onBackground = Color(0xFF111815),
        onSurfaceVariant = Color(0xFF56665E)
    );

    fun toThemeMode(): AppThemeMode = if (isDark) AppThemeMode.DARK else AppThemeMode.LIGHT

    fun toAccentColor(): AppAccentColor = when (this) {
        OBSIDIAN_MINT, EMERALD_PAPER -> AppAccentColor.MINT
        MIDNIGHT_GOLD -> AppAccentColor.GOLD
        CYBER_SAPPHIRE -> AppAccentColor.SAPPHIRE
        VELVET_ROSE -> AppAccentColor.ROSE
    }

    companion object {
        fun fromKey(key: String?): AppThemePreset {
            return entries.firstOrNull { it.key == key } ?: OBSIDIAN_MINT
        }
    }
}
