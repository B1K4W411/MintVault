package com.example.ui.theme

import androidx.compose.ui.graphics.Color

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

    companion object {
        fun fromKey(key: String?): AppThemePreset {
            return entries.firstOrNull { it.key == key } ?: OBSIDIAN_MINT
        }
    }
}
